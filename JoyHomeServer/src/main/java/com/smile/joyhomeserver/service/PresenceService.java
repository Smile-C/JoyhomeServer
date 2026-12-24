package com.smile.joyhomeserver.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线状态：记录每个成员各设备最后一次心跳时间。
 *
 * <p>状态只存在内存中，服务重启后由客户端下一次心跳自动恢复；
 * 单实例部署足够，多实例部署时应换成 Redis 等共享存储。</p>
 */
@Service
public class PresenceService {

    private static final String UNKNOWN_DEVICE = "unknown";

    private final ConcurrentHashMap<Long, ConcurrentHashMap<String, Long>> lastSeenByDevice =
            new ConcurrentHashMap<>();

    private final long timeoutSeconds;

    public PresenceService(@Value("${app.presence.timeout-seconds:5}") long timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    /**
     * 记录一次心跳。
     */
    public void heartbeat(long userId, String deviceId) {
        lastSeenByDevice.computeIfAbsent(userId, key -> new ConcurrentHashMap<>())
                .put(normalizeDeviceId(deviceId), System.currentTimeMillis());
    }

    /**
     * 主动下线：只移除该设备的心跳记录，不影响同账号其它设备。
     */
    public void offline(long userId, String deviceId) {
        Map<String, Long> devices = lastSeenByDevice.get(userId);
        if (devices != null) {
            devices.remove(normalizeDeviceId(deviceId));
        }
    }

    /**
     * 清除该成员所有设备的心跳记录（登录切换或退出登录时使用，token 已全部失效）。
     */
    public void offlineAll(long userId) {
        lastSeenByDevice.remove(userId);
    }

    /**
     * 当前在线成员 ID 列表，读取时顺带清理超时记录。
     */
    public List<Long> onlineUserIds() {
        long deadline = System.currentTimeMillis() - timeoutSeconds * 1000L;
        List<Long> online = new ArrayList<>();
        lastSeenByDevice.forEach((userId, devices) -> {
            devices.entrySet().removeIf(entry -> entry.getValue() < deadline);
            if (!devices.isEmpty()) {
                online.add(userId);
            }
        });
        Collections.sort(online);
        return online;
    }

    public long getTimeoutSeconds() {
        return timeoutSeconds;
    }

    private String normalizeDeviceId(String deviceId) {
        if (deviceId == null) {
            return UNKNOWN_DEVICE;
        }
        String trimmed = deviceId.trim();
        return trimmed.isEmpty() ? UNKNOWN_DEVICE : trimmed;
    }
}
