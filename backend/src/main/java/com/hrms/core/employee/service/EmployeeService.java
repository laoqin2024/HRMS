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
     * @param name 姓名（模糊查询，可选）
     * @param deptId 部门 ID（精确匹配，可选）
     * @param positionId 岗位 ID（精确匹配，可选）
     * @param status 员工状态（精确匹配，可选）
     * @param employmentType 用工类型（精确匹配，可选）
     * @param sortField 排序字段（白名单：id/employeeNo/name/hireDate/createTime，可选）
     * @param sortOrder 排序方向（asc/desc，可选，默认 asc）
     * @return 分页结果
     */
    Page<EmployeeVO> listVOPage(
            Integer pageNum,
            Integer pageSize,
            String name,
            Long deptId,
            Long positionId,
            Integer status,
            Integer employmentType,
            String sortField,
            String sortOrder
    );
    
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

