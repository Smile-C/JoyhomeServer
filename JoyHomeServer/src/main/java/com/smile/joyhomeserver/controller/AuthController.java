package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.BusinessException;
import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.LoginRequest;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.service.AccountService;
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

    public AuthController(AccountService accountService) {
        this.accountService = accountService;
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
        return Result.success(accountService.login(request));
    }

    /**
     * 使用 JWT 获取当前登录用户资料。
     */
    @GetMapping("/me")
    public Result<User> me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = extractToken(authorization);
        return Result.success(accountService.getCurrentUser(token));
    }

    /**
     * 退出登录：使当前账号已签发的 token 失效。
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        accountService.logout(extractToken(authorization));
        return Result.success(null);
    }

    private String extractToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BusinessException(401, "未登录或 token 缺失");
        }
        String token = authorization.substring(7).trim();
        if (token.isEmpty()) {
            throw new BusinessException(401, "未登录或 token 缺失");
        }
        return token;
    }
}
