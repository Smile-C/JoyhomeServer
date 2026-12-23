package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.AuthHeader;
import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.PresenceRequest;
import com.smile.joyhomeserver.dto.PresenceSnapshot;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.PresenceService;
import com.smile.joyhomeserver.websocket.PresenceWebSocketHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 在线状态 HTTP 接口（兼容 / 调试用）。主链路是 WebSocket 长连接 /api/presence/ws，
 * 状态变化会实时广播给所有长连接客户端。
 */
@RestController
@RequestMapping("/api/presence")
public class PresenceController {

    private final PresenceService presenceService;

    private final AccountService accountService;

    private final PresenceWebSocketHandler presenceWebSocketHandler;

    public PresenceController(PresenceService presenceService, AccountService accountService,
                              PresenceWebSocketHandler presenceWebSocketHandler) {
        this.presenceService = presenceService;
        this.accountService = accountService;
        this.presenceWebSocketHandler = presenceWebSocketHandler;
    }

    /**
     * 上报心跳，同时返回当前在线成员列表。
     */
    @PostMapping("/heartbeat")
    public Result<PresenceSnapshot> heartbeat(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) PresenceRequest request) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        presenceService.heartbeat(userId, request == null ? null : request.getDeviceId());
        presenceWebSocketHandler.broadcastSnapshot();
        return Result.success(new PresenceSnapshot(
                presenceService.onlineUserIds(),
                presenceService.getTimeoutSeconds()));
    }

    /**
     * 主动下线，移除当前设备的心跳记录。
     */
    @PostMapping("/offline")
    public Result<Void> offline(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) PresenceRequest request) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        presenceService.offline(userId, request == null ? null : request.getDeviceId());
        presenceWebSocketHandler.broadcastSnapshot();
        return Result.success(null);
    }
}
