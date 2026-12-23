package com.smile.joyhomeserver;

import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class UserMapperTests {

    @Autowired
    private UserMapper userMapper;

    @Test
    void insertAndQueryUser() {
        User user = new User();
        user.setName("张小明");
        user.setGender(1);
        user.setPhone("13800001234");
        user.setAvatar("https://example.com/avatar/1.png");
        user.setBirthTime(LocalDateTime.of(1990, 5, 20, 8, 30));
        user.setRelation("父亲");
        user.setRemark("测试数据，事务回滚");

        assertEquals(1, userMapper.insert(user));
        assertNotNull(user.getId());

        User saved = userMapper.selectById(user.getId());
        assertNotNull(saved);
        assertEquals("张小明", saved.getName());
        assertEquals(1, saved.getGender());
        assertEquals("13800001234", saved.getPhone());
        assertEquals("https://example.com/avatar/1.png", saved.getAvatar());
        assertEquals(LocalDateTime.of(1990, 5, 20, 8, 30), saved.getBirthTime());
        assertEquals("父亲", saved.getRelation());
        assertNotNull(saved.getCreateTime());
        assertNotNull(saved.getUpdateTime());
    }
}
