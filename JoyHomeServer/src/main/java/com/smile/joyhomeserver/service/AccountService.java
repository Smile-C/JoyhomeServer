package com.smile.joyhomeserver.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.entity.Account;

public interface AccountService extends IService<Account> {

    /**
     * 注册账号：创建账号和家庭成员资料，成功时无返回值。
     */
    void register(RegisterRequest request);
}
