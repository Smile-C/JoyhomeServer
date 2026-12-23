package com.smile.joyhomeserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.smile.joyhomeserver.common.BusinessException;
import com.smile.joyhomeserver.dto.LoginRequest;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.dto.UpdateUserRequest;
import com.smile.joyhomeserver.entity.Account;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.mapper.AccountMapper;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.JwtService;
import com.smile.joyhomeserver.service.UserService;
import io.jsonwebtoken.JwtException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class AccountServiceImpl extends ServiceImpl<AccountMapper, Account> implements AccountService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final JwtService jwtService;

    private final UserService userService;

    public AccountServiceImpl(JwtService jwtService, UserService userService) {
        this.jwtService = jwtService;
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

    @Override
    public String login(LoginRequest request) {
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        String password = request.getPassword();

        if (phone.isEmpty() || password == null || password.isEmpty()) {
            throw new BusinessException(400, "手机号或密码错误");
        }

        Account account = getOne(Wrappers.<Account>lambdaQuery().eq(Account::getPhone, phone));
        if (account == null || !password.equals(account.getPassword())) {
            throw new BusinessException(400, "手机号或密码错误");
        }

        return jwtService.generateToken(account);
    }

    @Override
    public User getCurrentUser(String token) {
        Account account = requireAccount(token, true);
        if (account.getUserId() == null) {
            return null;
        }
        return userService.getById(account.getUserId());
    }

    @Override
    public Long getCurrentUserId(String token) {
        Account account = requireAccount(token, true);
        if (account.getUserId() == null) {
            throw new BusinessException(400, "账号未关联家庭成员");
        }
        return account.getUserId();
    }

    @Override
    public Long logout(String token) {        // 退出接口不校验版本号：已失效的 token 再次退出不报错，版本继续递增。
        Account account = requireAccount(token, false);
        update(Wrappers.<Account>lambdaUpdate()
                .eq(Account::getId, account.getId())
                .setSql("token_version = token_version + 1"));
        return account.getUserId();
    }

    /**
     * 解析 token 并取出账号；verifyTokenVersion 为 true 时校验版本（退出登录后旧 token 失效）。
     */
    private Account requireAccount(String token, boolean verifyTokenVersion) {
        JwtService.TokenPayload payload;
        try {
            payload = jwtService.parseToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(401, "token 无效或已过期");
        }

        Account account = getById(payload.accountId());
        if (account == null) {
            throw new BusinessException(401, "账号不存在");
        }

        if (verifyTokenVersion) {
            int currentVersion = account.getTokenVersion() == null ? 0 : account.getTokenVersion();
            if (payload.version() != currentVersion) {
                throw new BusinessException(401, "token 已失效，请重新登录");
            }
        }
        return account;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
