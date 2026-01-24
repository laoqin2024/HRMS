package com.hrms.core.auth.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hrms.core.auth.entity.User;
import com.hrms.core.auth.mapper.UserMapper;
import com.hrms.core.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
}

