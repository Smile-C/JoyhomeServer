package com.smile.joyhomeserver.websocket;

import com.smile.joyhomeserver.service.PresenceService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 在线状态长连接：
 * 连接建立即在线，客户端每 2 秒发送一次 ping；超过 4 秒没收到 ping 视为异常断开。
 * 在线集合变化时立即广播给所有连接，不再依赖客户端轮询。
 */
@Component
public class PresenceWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(PresenceWebSocketHandler.class);

    /** 扫描超时连接的间隔。 */
    private static final long SWEEP_INTERVAL_MS = 500L;

    private static final int SEND_TIME_LIMIT_MS = 5_000;

    private static final int SEND_BUFFER_LIMIT = 64 * 1024;

    private final PresenceService presenceService;

    private final long socketTimeoutMillis;

    private final Map<String, Client> clients = new ConcurrentHashMap<>();

    private final ScheduledExecutorService sweeper = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "presence-ws-sweeper");
        thread.setDaemon(true);
        return thread;
    });

    private List<Long> lastSnapshot = List.of();

    public PresenceWebSocketHandler(PresenceService presenceService,
                                    @Value("${app.presence.socket-timeout-seconds:4}")
                                    long socketTimeoutSeconds) {
        this.presenceService = presenceService;
        this.socketTimeoutMillis = socketTimeoutSeconds * 1000L;
    }

    @PostConstruct
    void startSweeper() {
        sweeper.scheduleWithFixedDelay(
                this::sweep, SWEEP_INTERVAL_MS, SWEEP_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    void shutdown() {
        sweeper.shutdownNow();
        for (Client client : clients.values()) {
            closeQuietly(client.session, CloseStatus.SERVICE_RESTARTED);
        }
        clients.clear();
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(PresenceHandshakeInterceptor.ATTR_USER_ID);
        String deviceId = (String) session.getAttributes().get(PresenceHandshakeInterceptor.ATTR_DEVICE_ID);
        if (userId == null) {
            closeQuietly(session, CloseStatus.POLICY_VIOLATION);
            return;
        }

        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_MS, SEND_BUFFER_LIMIT);
        Client client = new Client(decorated, userId, deviceId, System.currentTimeMillis());
        clients.put(decorated.getId(), client);

        presenceService.heartbeat(userId, deviceId);
        // 在线集合变化时广播会带上新连接；没变化时单独补一份初始快照。
        if (!broadcastSnapshot()
                && !send(client, toJson(presenceService.onlineUserIds()))) {
            removeClient(client, CloseStatus.SERVER_ERROR);
        }
        log.info("presence ws connected: userId={}, deviceId={}", userId, deviceId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Client client = clients.get(session.getId());
        if (client == null) {
            return;
        }
        client.lastSeen = System.currentTimeMillis();
        if ("offline".equals(message.getPayload())) {
            removeClient(client, CloseStatus.NORMAL);
        } else {
            presenceService.heartbeat(client.userId, client.deviceId);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("presence ws transport error: {}", exception.getMessage());
        Client client = clients.get(session.getId());
        if (client != null) {
            removeClient(client, CloseStatus.SERVER_ERROR);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Client client = clients.remove(session.getId());
        if (client != null) {
            offlineIfNoSessions(client.userId, client.deviceId);
            broadcastSnapshot();
            log.info("presence ws closed: userId={}, deviceId={}, status={}",
                    client.userId, client.deviceId, status);
        }
    }

    /**
     * 退出登录时断开该成员的所有连接。
     */
    public void closeUserSessions(long userId) {
        for (Client client : new ArrayList<>(clients.values())) {
            if (client.userId == userId) {
                removeClient(client, new CloseStatus(4001, "logout"));
            }
        }
    }

    /**
     * 广播最新在线集合；集合没有变化时跳过，避免重复推送。
     *
     * @return 是否真的发送了广播
     */
    public synchronized boolean broadcastSnapshot() {
        while (true) {
            List<Long> snapshot = presenceService.onlineUserIds();
            if (snapshot.equals(lastSnapshot)) {
                return false;
            }
            lastSnapshot = snapshot;
            String json = toJson(snapshot);
            boolean removed = false;
            for (Client client : new ArrayList<>(clients.values())) {
                if (!send(client, json)) {
                    clients.remove(client.session.getId(), client);
                    offlineIfNoSessions(client.userId, client.deviceId);
                    closeQuietly(client.session, CloseStatus.SERVER_ERROR);
                    removed = true;
                }
            }
            if (!removed) {
                return true;
            }
            // 有发送失败的连接被移除，再按最新集合广播一轮。
        }
    }

    private void sweep() {
        try {
            long now = System.currentTimeMillis();
            for (Client client : new ArrayList<>(clients.values())) {
                if (now - client.lastSeen > socketTimeoutMillis) {
                    log.info("presence ws timeout: userId={}, deviceId={}",
                            client.userId, client.deviceId);
                    removeClient(client, new CloseStatus(4000, "presence timeout"));
                }
            }
        } catch (RuntimeException e) {
            log.warn("presence sweep failed", e);
        }
    }

    private void removeClient(Client client, CloseStatus status) {
        if (clients.remove(client.session.getId(), client)) {
            offlineIfNoSessions(client.userId, client.deviceId);
            broadcastSnapshot();
        }
        closeQuietly(client.session, status);
    }

    /**
     * 同一设备可能因为网络切换出现新旧连接短暂并存，只有该设备已经没有任何连接时才下线。
     */
    private void offlineIfNoSessions(long userId, String deviceId) {
        String normalizedDeviceId = normalizeDeviceId(deviceId);
        for (Client client : clients.values()) {
            if (client.userId == userId
                    && normalizedDeviceId.equals(normalizeDeviceId(client.deviceId))) {
                return;
            }
        }
        presenceService.offline(userId, deviceId);
    }

    private String normalizeDeviceId(String deviceId) {
        if (deviceId == null) {
            return "unknown";
        }
        String trimmed = deviceId.trim();
        return trimmed.isEmpty() ? "unknown" : trimmed;
    }

    private boolean send(Client client, String json) {
        try {
            client.session.sendMessage(new TextMessage(json));
            return true;
        } catch (IOException | RuntimeException e) {
            log.warn("presence ws send failed: userId={}, {}", client.userId, e.getMessage());
            return false;
        }
    }

    private void closeQuietly(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (IOException | RuntimeException ignored) {
            // 连接已经不可用，无需额外处理。
        }
    }

    private String toJson(List<Long> onlineUserIds) {
        StringBuilder json = new StringBuilder("{\"onlineUserIds\":[");
        for (int i = 0; i < onlineUserIds.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(onlineUserIds.get(i));
        }
        return json.append("]}").toString();
    }

    private static final class Client {

        private final WebSocketSession session;

        private final long userId;

        private final String deviceId;

        private volatile long lastSeen;

        private Client(WebSocketSession session, long userId, String deviceId, long lastSeen) {
            this.session = session;
            this.userId = userId;
            this.deviceId = deviceId;
            this.lastSeen = lastSeen;
        }
    }
}
