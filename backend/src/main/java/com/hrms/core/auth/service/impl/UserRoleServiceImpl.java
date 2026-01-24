package com.hrms.core.auth.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hrms.core.auth.entity.UserRole;
import com.hrms.core.auth.mapper.UserRoleMapper;
import com.hrms.core.auth.service.UserRoleService;
import org.springframework.stereotype.Service;

@Service
public class UserRoleServiceImpl extends ServiceImpl<UserRoleMapper, UserRole> implements UserRoleService {
}
