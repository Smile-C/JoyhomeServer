package com.smile.joyhomeserver.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.mapper.UserMapper;
import com.smile.joyhomeserver.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
}
