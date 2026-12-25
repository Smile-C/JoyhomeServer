package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.AuthHeader;
import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.LoginRequest;
import com.smile.joyhomeserver.dto.IpLocation;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.PresenceService;
import com.smile.joyhomeserver.service.IpLocationService;
import jakarta.servlet.http.HttpServletRequest;
import com.smile.joyhomeserver.websocket.PresenceWebSocketHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountService accountService;

    private final PresenceService presenceService;

    private final PresenceWebSocketHandler presenceWebSocketHandler;

    private final IpLocationService ipLocationService;

    public AuthController(AccountService accountService, PresenceService presenceService,
                          PresenceWebSocketHandler presenceWebSocketHandler,
                          IpLocationService ipLocationService) {
        this.accountService = accountService;
        this.presenceService = presenceService;
        this.presenceWebSocketHandler = presenceWebSocketHandler;
        this.ipLocationService = ipLocationService;
    }

    /**
     * 注册账号，成功时只返回成功状态。
     */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterRequest request) {
        accountService.register(request);
        return Result.success(null);
    }

    /**
     * 手机号 + 密码登录，成功时 data 为 JWT 字符串。
     */
    @PostMapping("/login")
    public Result<String> login(@RequestBody LoginRequest request) {
        String token = accountService.login(request);
        // 新登录会淘汰旧 token，同时清理旧设备的在线连接和状态。
        User user = accountService.getCurrentUser(token);
        if (user != null) {
            presenceWebSocketHandler.closeUserSessions(user.getId());
            presenceService.offlineAll(user.getId());
            presenceWebSocketHandler.broadcastSnapshot();
        }
        return Result.success(token);
    }

    /**
     * 使用 JWT 获取当前登录用户资料。
     */
    @GetMapping("/me")
    public Result<User> me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = AuthHeader.extractBearer(authorization);
        return Result.success(accountService.getCurrentUser(token));
    }

    /** 获取当前设备的 IP 属地。局域网地址返回“局域网”。 */
    @GetMapping("/ip-location")
    public Result<IpLocation> ipLocation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            HttpServletRequest request) {
        accountService.getCurrentUser(AuthHeader.extractBearer(authorization));
        String forwarded = request.getHeader("X-Forwarded-For");
        String realIp = request.getHeader("X-Real-IP");
        String ip = forwarded != null && !forwarded.isBlank()
                ? forwarded.split(",")[0].trim()
                : (realIp == null || realIp.isBlank() ? request.getRemoteAddr() : realIp);
        return Result.success(ipLocationService.lookup(ip));
    }

    /**
     * 退出登录：使当前账号已签发的 token 失效。
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = accountService.logout(AuthHeader.extractBearer(authorization));
        // 退出后该账号所有设备的 token 都已失效，在线状态和长连接一并清除。
        if (userId != null) {
            presenceWebSocketHandler.closeUserSessions(userId);
            presenceService.offlineAll(userId);
            presenceWebSocketHandler.broadcastSnapshot();
        }
        return Result.success(null);
    }
}
