package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 获取所有家庭成员信息。
     */
    @GetMapping
    public Result<List<User>> listAll() {
        List<User> users = userService.list();
        return Result.success(users);
    }
}
