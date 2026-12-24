package com.smile.joyhomeserver.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.smile.joyhomeserver.dto.LoginRequest;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.dto.UpdateUserRequest;
import com.smile.joyhomeserver.entity.Account;
import com.smile.joyhomeserver.entity.User;

public interface AccountService extends IService<Account> {

    /**
     * 注册账号：创建账号和家庭成员资料，成功时无返回值。
     */
    void register(RegisterRequest request);

    /**
     * 手机号 + 密码登录，成功时使旧 token 失效并返回新的 JWT 字符串。
     */
    String login(LoginRequest request);

    /**
     * 根据 JWT 获取当前登录用户资料，token 无效时抛业务异常。
     */
    User getCurrentUser(String token);

    /**
     * 根据 JWT 获取当前登录账号关联的家庭成员 ID，token 无效时抛业务异常。
     */
    Long getCurrentUserId(String token);

    /**
     * 修改当前登录成员的资料，返回更新后的资料；token 无效时抛业务异常。
     */
    User updateCurrentUser(String token, UpdateUserRequest request);

    /**
     * 退出登录：递增 token 版本，使该账号已签发的 token 全部失效。
     *
     * @return 账号关联的家庭成员 ID，未关联时返回 null
     */
    Long logout(String token);
}
