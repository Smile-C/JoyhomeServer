package com.smile.joyhomeserver.websocket;

import com.smile.joyhomeserver.common.AuthHeader;
import com.smile.joyhomeserver.common.BusinessException;
import com.smile.joyhomeserver.service.AccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手鉴权：从 Authorization 头解析 JWT，并取查询参数里的 deviceId。
 */
@Component
public class PresenceHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_USER_ID = "presenceUserId";

    public static final String ATTR_DEVICE_ID = "presenceDeviceId";

    private static final Logger log = LoggerFactory.getLogger(PresenceHandshakeInterceptor.class);

    private final AccountService accountService;

    public PresenceHandshakeInterceptor(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        try {
            String token = AuthHeader.extractBearer(request.getHeaders().getFirst("Authorization"));
            Long userId = accountService.getCurrentUserId(token);
            String deviceId = UriComponentsBuilder.fromUri(request.getURI())
                    .build()
                    .getQueryParams()
                    .getFirst("deviceId");
            attributes.put(ATTR_USER_ID, userId);
            attributes.put(ATTR_DEVICE_ID, deviceId);
            return true;
        } catch (BusinessException e) {
            log.warn("presence handshake rejected: {}", e.getMessage());
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        } catch (RuntimeException e) {
            log.warn("presence handshake failed", e);
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
