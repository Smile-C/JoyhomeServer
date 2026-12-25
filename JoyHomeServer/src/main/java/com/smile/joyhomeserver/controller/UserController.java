package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.AuthHeader;
import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.UpdateUserRequest;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.AvatarStorageService;
import com.smile.joyhomeserver.service.UserService;
import com.smile.joyhomeserver.service.FamilyService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    private final AccountService accountService;

    private final AvatarStorageService avatarStorageService;

    private final FamilyService familyService;

    public UserController(UserService userService, AccountService accountService,
                          AvatarStorageService avatarStorageService, FamilyService familyService) {
        this.userService = userService;
        this.accountService = accountService;
        this.avatarStorageService = avatarStorageService;
        this.familyService = familyService;
    }

    /** 获取当前登录账号所属家庭的成员信息。 */
    @GetMapping
    public Result<List<User>> listAll(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        List<User> users = familyService.getMemberUsers(userId);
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

    /** 上传当前用户头像，返回服务端生成的头像地址；客户端无需填写 URL。 */
    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> uploadAvatar(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestPart("file") MultipartFile file,
            HttpServletRequest request) {
        String token = AuthHeader.extractBearer(authorization);
        Long userId = accountService.getCurrentUserId(token);
        User currentUser = userService.getById(userId);
        String filename = avatarStorageService.store(file);
        String avatarPath = request.getContextPath() + "/api/users/avatar/" + filename;
        String avatarUrl = ServletUriComponentsBuilder.fromRequest(request)
                .replacePath(avatarPath)
                .replaceQuery(null)
                .build()
                .toUriString();
        boolean updated = userService.update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                // 数据库保存相对路径，避免把某次登录使用的 IP 固化到头像数据中。
                .set(User::getAvatar, avatarPath));
        if (!updated) {
            avatarStorageService.delete(filename);
            throw new com.smile.joyhomeserver.common.BusinessException(404, "家庭成员不存在");
        }
        if (currentUser != null && currentUser.getAvatar() != null) {
            String oldFilename = currentUser.getAvatar()
                    .substring(currentUser.getAvatar().lastIndexOf('/') + 1);
            if (!oldFilename.equals(filename)) {
                avatarStorageService.delete(oldFilename);
            }
        }
        return Result.success(avatarUrl);
    }

    /** 头像图片公开读取，便于 Glide 直接加载，不需要把 JWT 放进图片请求。 */
    @GetMapping("/avatar/{filename:.+}")
    public ResponseEntity<Resource> getAvatar(@PathVariable String filename) {
        Resource resource = avatarStorageService.load(filename);
        if (resource == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .contentType(MediaType.parseMediaType(avatarStorageService.contentType(filename)))
                .body(resource);
    }
}
