package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.AuthHeader;
import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.UpdateUserRequest;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    private final AccountService accountService;

    public UserController(UserService userService, AccountService accountService) {
        this.userService = userService;
        this.accountService = accountService;
    }

    /**
     * 获取所有家庭成员信息。
     */
    @GetMapping
    public Result<List<User>> listAll() {
        List<User> users = userService.list();
        return Result.success(users);
    }

    /**
     * 修改当前登录成员的资料（含头像），返回更新后的资料。
     */
    @PutMapping("/me")
    public Result<User> updateMe(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody UpdateUserRequest request) {
        String token = AuthHeader.extractBearer(authorization);
        return Result.success(accountService.updateCurrentUser(token, request));
    }
}
