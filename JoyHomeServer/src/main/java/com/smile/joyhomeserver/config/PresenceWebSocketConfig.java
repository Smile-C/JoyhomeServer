package com.smile.joyhomeserver.config;

import com.smile.joyhomeserver.websocket.PresenceHandshakeInterceptor;
import com.smile.joyhomeserver.websocket.PresenceWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 在线状态 WebSocket 配置。
 */
@Configuration
@EnableWebSocket
public class PresenceWebSocketConfig implements WebSocketConfigurer {

    private final PresenceWebSocketHandler presenceWebSocketHandler;

    private final PresenceHandshakeInterceptor presenceHandshakeInterceptor;

    public PresenceWebSocketConfig(PresenceWebSocketHandler presenceWebSocketHandler,
                                   PresenceHandshakeInterceptor presenceHandshakeInterceptor) {
        this.presenceWebSocketHandler = presenceWebSocketHandler;
        this.presenceHandshakeInterceptor = presenceHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(presenceWebSocketHandler, "/api/presence/ws")
                .addInterceptors(presenceHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
