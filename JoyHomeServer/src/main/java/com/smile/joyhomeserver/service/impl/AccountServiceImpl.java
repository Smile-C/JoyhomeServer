package com.smile.joyhomeserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.smile.joyhomeserver.common.BusinessException;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.entity.Account;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.mapper.AccountMapper;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class AccountServiceImpl extends ServiceImpl<AccountMapper, Account> implements AccountService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final UserService userService;

    public AccountServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        String name = request.getName() == null ? "" : request.getName().trim();
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        String password = request.getPassword();
        Integer gender = request.getGender();
        String relation = trimToNull(request.getRelation());
        String remark = trimToNull(request.getRemark());

        if (name.isEmpty()) {
            throw new BusinessException(400, "真实姓名不能为空");
        }
        if (name.length() > 50) {
            throw new BusinessException(400, "真实姓名长度不能超过50");
        }
        if (gender == null || (gender != 1 && gender != 2)) {
            throw new BusinessException(400, "性别只能为1（男）或2（女）");
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        if (password == null || password.length() < 6 || password.length() > 32) {
            throw new BusinessException(400, "密码长度需为6-32位");
        }
        if (relation != null && relation.length() > 20) {
            throw new BusinessException(400, "家庭关系长度不能超过20");
        }
        if (remark != null && remark.length() > 255) {
            throw new BusinessException(400, "备注长度不能超过255");
        }

        long existing = count(Wrappers.<Account>lambdaQuery().eq(Account::getPhone, phone));
        if (existing > 0) {
            throw new BusinessException(400, "手机号已注册");
        }

        User user = new User();
        user.setName(name);
        user.setGender(gender);
        user.setPhone(phone);
        user.setBirthTime(request.getBirthTime());
        user.setRelation(relation);
        user.setRemark(remark);
        userService.save(user);

        Account account = new Account();
        account.setPhone(phone);
        // TODO 当前按需求明文存储，生产环境应改为 BCrypt 等加盐哈希
        account.setPassword(password);
        account.setUserId(user.getId());
        try {
            save(account);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "手机号已注册");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
