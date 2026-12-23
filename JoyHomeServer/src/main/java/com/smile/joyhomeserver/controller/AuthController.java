package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.service.AccountService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
}
