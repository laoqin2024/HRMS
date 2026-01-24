package com.hrms.core.department.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hrms.core.department.entity.Department;
import com.hrms.core.department.mapper.DepartmentMapper;
import com.hrms.core.department.service.DepartmentService;
import org.springframework.stereotype.Service;

@Service
public class DepartmentServiceImpl extends ServiceImpl<DepartmentMapper, Department> implements DepartmentService {
}

