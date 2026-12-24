package com.smile.joyhomeserver;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smile.joyhomeserver.common.BusinessException;
import com.smile.joyhomeserver.dto.LoginRequest;
import com.smile.joyhomeserver.dto.RegisterRequest;
import com.smile.joyhomeserver.dto.UpdateUserRequest;
import com.smile.joyhomeserver.entity.Account;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class AccountServiceTests {

    @Autowired
    private AccountService accountService;

    @Autowired
    private UserService userService;

    @Test
    void registerCreatesAccountAndUser() {
        RegisterRequest request = request("13900001111", "secret123");
        request.setBirthTime(LocalDateTime.of(1990, 5, 20, 8, 30));
        request.setRelation("父亲");
        request.setRemark("注册测试");

        accountService.register(request);

        Account savedAccount = accountService.getOne(
                Wrappers.<Account>lambdaQuery().eq(Account::getPhone, "13900001111"));
        assertNotNull(savedAccount);
        assertEquals("secret123", savedAccount.getPassword());
        assertNotNull(savedAccount.getUserId());

        User savedUser = userService.getById(savedAccount.getUserId());
        assertNotNull(savedUser);
        assertEquals("测试用户", savedUser.getName());
        assertEquals(1, savedUser.getGender());
        assertEquals("13900001111", savedUser.getPhone());
        assertEquals(LocalDateTime.of(1990, 5, 20, 8, 30), savedUser.getBirthTime());
        assertEquals("父亲", savedUser.getRelation());
        assertEquals("注册测试", savedUser.getRemark());
        assertNull(savedUser.getAvatar());
    }

    @Test
    void duplicatePhoneIsRejected() {
        accountService.register(request("13900002222", "secret123"));

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.register(request("13900002222", "another123")));
        assertEquals("手机号已注册", e.getMessage());
    }

    @Test
    void invalidPhoneIsRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.register(request("12345", "secret123")));
        assertEquals("手机号格式不正确", e.getMessage());
    }

    @Test
    void shortPasswordIsRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.register(request("13900003333", "123")));
        assertEquals("密码长度需为6-32位", e.getMessage());
    }

    @Test
    void blankNameIsRejected() {
        RegisterRequest request = request("13900004444", "secret123");
        request.setName("   ");

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.register(request));
        assertEquals("真实姓名不能为空", e.getMessage());
    }

    @Test
    void invalidGenderIsRejected() {
        RegisterRequest request = request("13900005555", "secret123");
        request.setGender(3);

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.register(request));
        assertEquals("性别只能为1（男）或2（女）", e.getMessage());
    }

    @Test
    void loginReturnsToken() {
        accountService.register(request("13900006666", "secret123"));

        String token = accountService.login(loginRequest("13900006666", "secret123"));

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        accountService.register(request("13900007777", "secret123"));

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.login(loginRequest("13900007777", "wrong123")));
        assertEquals("手机号或密码错误", e.getMessage());
    }

    @Test
    void loginWithUnknownPhoneIsRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.login(loginRequest("13900008888", "secret123")));
        assertEquals("手机号或密码错误", e.getMessage());
    }

    @Test
    void currentUserFromTokenReturnsUser() {
        accountService.register(request("13900009999", "secret123"));
        String token = accountService.login(loginRequest("13900009999", "secret123"));

        User currentUser = accountService.getCurrentUser(token);

        assertNotNull(currentUser);
        assertEquals("测试用户", currentUser.getName());
        assertEquals("13900009999", currentUser.getPhone());
    }

    @Test
    void invalidTokenIsRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.getCurrentUser("invalid.token.value"));
        assertEquals("token 无效或已过期", e.getMessage());
    }

    @Test
    void logoutInvalidatesToken() {
        accountService.register(request("13900010001", "secret123"));
        String token = accountService.login(loginRequest("13900010001", "secret123"));
        assertNotNull(accountService.getCurrentUser(token));

        accountService.logout(token);

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.getCurrentUser(token));
        assertEquals("token 已失效，请重新登录", e.getMessage());
    }

    @Test
    void loginAgainAfterLogoutWorks() {
        accountService.register(request("13900010002", "secret123"));
        String oldToken = accountService.login(loginRequest("13900010002", "secret123"));
        accountService.logout(oldToken);

        String newToken = accountService.login(loginRequest("13900010002", "secret123"));

        assertNotNull(newToken);
        assertNotNull(accountService.getCurrentUser(newToken));
    }

    @Test
    void updateCurrentUserChangesProfile() {
        accountService.register(request("13900020001", "secret123"));
        String token = accountService.login(loginRequest("13900020001", "secret123"));

        UpdateUserRequest update = updateRequest("新名字", 2);
        update.setAvatar("https://example.com/avatar.png");
        update.setBirthTime(LocalDateTime.of(1990, 1, 2, 3, 4));
        update.setRelation("母亲");
        update.setRemark("修改后的备注");

        User updated = accountService.updateCurrentUser(token, update);

        assertNotNull(updated);
        assertEquals("新名字", updated.getName());
        assertEquals(2, updated.getGender());
        assertEquals("https://example.com/avatar.png", updated.getAvatar());
        assertEquals(LocalDateTime.of(1990, 1, 2, 3, 4), updated.getBirthTime());
        assertEquals("母亲", updated.getRelation());
        assertEquals("修改后的备注", updated.getRemark());
        // 手机号属于账号身份，资料修改不会改动它。
        assertEquals("13900020001", updated.getPhone());

        User reloaded = userService.getById(updated.getId());
        assertEquals("新名字", reloaded.getName());
        assertEquals("https://example.com/avatar.png", reloaded.getAvatar());
    }

    @Test
    void updateCurrentUserClearsOptionalFields() {
        accountService.register(request("13900020002", "secret123"));
        String token = accountService.login(loginRequest("13900020002", "secret123"));
        UpdateUserRequest initial = updateRequest("测试用户", 1);
        initial.setAvatar("https://example.com/avatar.png");
        initial.setBirthTime(LocalDateTime.of(1990, 1, 2, 3, 4));
        initial.setRelation("父亲");
        initial.setRemark("备注");
        accountService.updateCurrentUser(token, initial);

        UpdateUserRequest cleared = updateRequest("测试用户", 1);
        cleared.setAvatar("  ");
        cleared.setRelation("");
        cleared.setRemark(null);
        User updated = accountService.updateCurrentUser(token, cleared);

        assertNull(updated.getAvatar());
        assertNull(updated.getBirthTime());
        assertNull(updated.getRelation());
        assertNull(updated.getRemark());
    }

    @Test
    void updateCurrentUserRejectsBlankName() {
        accountService.register(request("13900020003", "secret123"));
        String token = accountService.login(loginRequest("13900020003", "secret123"));
        UpdateUserRequest update = updateRequest("   ", 1);

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.updateCurrentUser(token, update));
        assertEquals("真实姓名不能为空", e.getMessage());
    }

    @Test
    void updateCurrentUserRejectsInvalidGender() {
        accountService.register(request("13900020004", "secret123"));
        String token = accountService.login(loginRequest("13900020004", "secret123"));
        UpdateUserRequest update = updateRequest("测试用户", 3);

        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.updateCurrentUser(token, update));
        assertEquals("性别只能为1（男）或2（女）", e.getMessage());
    }

    @Test
    void updateCurrentUserRejectsInvalidToken() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> accountService.updateCurrentUser("invalid.token.value", updateRequest("测试用户", 1)));
        assertEquals("token 无效或已过期", e.getMessage());
    }

    private UpdateUserRequest updateRequest(String name, Integer gender) {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setName(name);
        request.setGender(gender);
        return request;
    }

    private RegisterRequest request(String phone, String password) {
        RegisterRequest request = new RegisterRequest();
        request.setName("测试用户");
        request.setGender(1);
        request.setPhone(phone);
        request.setPassword(password);
        return request;
    }

    private LoginRequest loginRequest(String phone, String password) {
        LoginRequest request = new LoginRequest();
        request.setPhone(phone);
        request.setPassword(password);
        return request;
    }
}
