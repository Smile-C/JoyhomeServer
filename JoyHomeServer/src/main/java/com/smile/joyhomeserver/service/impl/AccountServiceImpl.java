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
import com.smile.joyhomeserver.service.FamilyService;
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

    private final FamilyService familyService;

    public AccountServiceImpl(JwtService jwtService, UserService userService,
                              FamilyService familyService) {
        this.jwtService = jwtService;
        this.userService = userService;
        this.familyService = familyService;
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

        String inviteCode = trimToNull(request.getInviteCode());
        if (inviteCode != null) {
            // 先校验邀请码，避免邀请码错误却创建出无法加入家庭的账号。
            familyService.validateInvitation(inviteCode);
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
        if (inviteCode != null) {
            // 注册只认领邀请码，加入家庭前仍需用户在族谱页明确确认。
            familyService.claimInvitationForUser(inviteCode, user.getId());
        }
    }

    @Override
    @Transactional
    public String login(LoginRequest request) {
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        String password = request.getPassword();

        if (phone.isEmpty() || password == null || password.isEmpty()) {
            throw new BusinessException(400, "手机号或密码错误");
        }

        // 锁住账号行，避免同一账号并发登录时生成相同版本的 token。
        Account account = getOne(Wrappers.<Account>lambdaQuery()
                .eq(Account::getPhone, phone)
                .last("FOR UPDATE"));
        if (account == null || !password.equals(account.getPassword())) {
            throw new BusinessException(400, "手机号或密码错误");
        }

        // 每次登录都递增版本号，淘汰该账号在其它设备上已经签发的 token。
        int nextTokenVersion = (account.getTokenVersion() == null ? 0 : account.getTokenVersion()) + 1;
        boolean updated = update(Wrappers.<Account>lambdaUpdate()
                .eq(Account::getId, account.getId())
                .set(Account::getTokenVersion, nextTokenVersion));
        if (!updated) {
            throw new BusinessException(500, "登录状态更新失败");
        }
        account.setTokenVersion(nextTokenVersion);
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
    public User updateCurrentUser(String token, UpdateUserRequest request) {
        Long userId = getCurrentUserId(token);

        String name = request.getName() == null ? "" : request.getName().trim();
        Integer gender = request.getGender();
        String avatar = trimToNull(request.getAvatar());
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
        if (avatar != null && avatar.length() > 255) {
            throw new BusinessException(400, "头像地址长度不能超过255");
        }
        if (relation != null && relation.length() > 20) {
            throw new BusinessException(400, "家庭关系长度不能超过20");
        }
        if (remark != null && remark.length() > 255) {
            throw new BusinessException(400, "备注长度不能超过255");
        }

        // 显式 set 每个字段，保证头像、出生时间等可选字段传 null 时能被清空。
        boolean updated = userService.update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getName, name)
                .set(User::getGender, gender)
                .set(User::getAvatar, avatar)
                .set(User::getBirthTime, request.getBirthTime())
                .set(User::getRelation, relation)
                .set(User::getRemark, remark));
        if (!updated) {
            throw new BusinessException(404, "家庭成员不存在");
        }
        return userService.getById(userId);
    }

    @Override
    public Long logout(String token) {
        // 退出也校验版本号，避免已经被新登录淘汰的旧 token 影响当前会话。
        Account account = requireAccount(token, true);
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
