package com.hrms.core.employee.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hrms.core.employee.entity.Employee;
import com.hrms.core.employee.dto.EmployeeVO;
import com.hrms.core.employee.dto.EmployeeSaveRequest;

import java.util.List;

public interface EmployeeService extends IService<Employee> {
    /**
     * 获取员工列表（包含计算字段 age）
     */
    List<EmployeeVO> listVO();
    
    /**
     * 分页查询员工列表（包含计算字段 age）
     * 
     * @param pageNum 页码（从 1 开始）
     * @param pageSize 每页大小
     * @return 分页结果
     */
    Page<EmployeeVO> listVOPage(Integer pageNum, Integer pageSize);
    
    /**
     * 根据 ID 获取员工详情（包含计算字段 age）
     */
    EmployeeVO getVOById(Long id);
    
    /**
     * 保存员工（新增）
     */
    void saveEmployee(EmployeeSaveRequest request);
    
    /**
     * 更新员工
     */
    void updateEmployee(EmployeeSaveRequest request);
}

