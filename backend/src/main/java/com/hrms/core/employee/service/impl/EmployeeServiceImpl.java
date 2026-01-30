package com.hrms.core.employee.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hrms.core.employee.entity.Employee;
import com.hrms.core.employee.mapper.EmployeeMapper;
import com.hrms.core.employee.service.EmployeeService;
import com.hrms.core.employee.dto.EmployeeVO;
import com.hrms.core.employee.dto.EmployeeSaveRequest;
import com.hrms.core.common.enums.EmployeeEnums;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmployeeServiceImpl extends ServiceImpl<EmployeeMapper, Employee> implements EmployeeService {
    
    private static final Logger log = LoggerFactory.getLogger(EmployeeServiceImpl.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public List<EmployeeVO> listVO() {
        List<Employee> employees = this.list(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Employee>()
                .orderByAsc(Employee::getId)
        );
        return employees.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
    }
    
    @Override
    public Page<EmployeeVO> listVOPage(
            Integer pageNum,
            Integer pageSize,
            String name,
            Long deptId,
            Long positionId,
            Integer status,
            Integer employmentType,
            String sortField,
            String sortOrder) {
        // 1. 构造分页对象
        Page<Employee> page = new Page<>(pageNum, pageSize);
        
        // 2. 构造查询条件（过滤 + 排序）
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Employee> wrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        
        // 2.1 过滤条件（仅当参数非空时追加）
        if (name != null && !name.trim().isEmpty()) {
            wrapper.like(Employee::getName, name.trim());
        }
        if (deptId != null) {
            wrapper.eq(Employee::getDeptId, deptId);
        }
        if (positionId != null) {
            wrapper.eq(Employee::getPositionId, positionId);
        }
        if (status != null) {
            wrapper.eq(Employee::getStatus, status);
        }
        if (employmentType != null) {
            wrapper.eq(Employee::getEmploymentType, employmentType);
        }
        
        // 2.2 排序（白名单 + 默认 id asc）
        applySort(wrapper, sortField, sortOrder);
        
        // 3. 分页查询
        Page<Employee> employeePage = this.page(page, wrapper);
        
        // 4. 转换为 VO（复用现有 convertToVO）
        List<EmployeeVO> voList = employeePage.getRecords().stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        
        // 5. 构造返回结果
        Page<EmployeeVO> voPage = new Page<>(pageNum, pageSize);
        voPage.setTotal(employeePage.getTotal());
        voPage.setRecords(voList);
        
        return voPage;
    }
    
    @Override
    public EmployeeVO getVOById(Long id) {
        Employee employee = this.getById(id);
        if (employee == null) {
            return null;
        }
        return convertToVO(employee);
    }
    
    @Override
    public void saveEmployee(EmployeeSaveRequest request) {
        Employee employee = mapRequestToEntity(request);
        employee.setCreateTime(LocalDateTime.now());
        employee.setUpdateTime(LocalDateTime.now());
        this.save(employee);
    }
    
    @Override
    public void updateEmployee(EmployeeSaveRequest request) {
        Employee employee = mapRequestToEntity(request);
        // 更新时只设置 updateTime，不设置 createTime（保持数据库原值）
        employee.setUpdateTime(LocalDateTime.now());
        // 注意：createTime 不设置，MyBatis-Plus updateById 不会更新该字段
        this.updateById(employee);
    }
    
    /**
     * 将 EmployeeSaveRequest 映射到 Employee 实体
     * 确保枚举字段类型安全（Integer）+ 关键字段显式映射（防止静默丢失）
     */
    private Employee mapRequestToEntity(EmployeeSaveRequest request) {
        Employee employee = new Employee();
        
        // 使用 BeanUtils 自动映射大部分字段
        BeanUtils.copyProperties(request, employee);
        
        // 关键字段显式映射兜底（防止静默丢失）
        
        // 1. 双命名字段兜底：deptId vs departmentId
        if (employee.getDeptId() == null && request.getDeptId() != null) {
            employee.setDeptId(request.getDeptId());
        }
        
        // 2. 双命名字段兜底：idCard vs idCardNo
        if (employee.getIdCard() == null && request.getIdCard() != null) {
            employee.setIdCard(request.getIdCard());
        }
        
        // 3. 枚举字段显式确保为 Integer（防止类型污染）
        employee.setGender(request.getGender());
        employee.setEmploymentType(request.getEmploymentType());
        employee.setStatus(request.getStatus());
        
        // 4. 工作信息字段显式映射
        employee.setPositionId(request.getPositionId());
        employee.setSupervisorId(request.getSupervisorId());
        employee.setWorkLocation(request.getWorkLocation());
        
        // 5. 紧急联系人字段显式映射
        employee.setEmergencyContactName(request.getEmergencyContactName());
        employee.setEmergencyContactPhone(request.getEmergencyContactPhone());
        employee.setEmergencyContactAddress(request.getEmergencyContactAddress());
        
        return employee;
    }
    
    /**
     * 将 Employee 转换为 EmployeeVO，并计算 age 和注入枚举 label
     * 
     * 策略：使用显式字段映射白名单，避免 BeanUtils 引入多余字段
     * 
     * age 计算规则：
     * - birthDate != null: age = Period.between(birthDate, LocalDate.now()).getYears()
     * - birthDate == null: age = null
     */
    private EmployeeVO convertToVO(Employee employee) {
        EmployeeVO vo = new EmployeeVO();
        
        // ===== 显式字段映射白名单（推荐策略，避免 BeanUtils 引入风险）=====
        
        // 基础信息
        vo.setId(employee.getId());
        vo.setEmployeeNo(employee.getEmployeeNo());
        vo.setName(employee.getName());
        vo.setGender(employee.getGender());
        vo.setBirthDate(employee.getBirthDate());
        vo.setIdCard(employee.getIdCard());  // ✅ 只映射 idCard，不映射 idCardNo
        vo.setPhone(employee.getPhone());
        vo.setEmail(employee.getEmail());
        vo.setAddress(employee.getAddress());
        
        // 户籍信息
        vo.setHukouProvince(employee.getHukouProvince());
        vo.setHukouCity(employee.getHukouCity());
        vo.setHukouDistrict(employee.getHukouDistrict());
        vo.setHukouAddressDetail(employee.getHukouAddressDetail());
        vo.setHukouPostalCode(employee.getHukouPostalCode());
        
        // 现居信息
        vo.setResidenceProvince(employee.getResidenceProvince());
        vo.setResidenceCity(employee.getResidenceCity());
        vo.setResidenceDistrict(employee.getResidenceDistrict());
        vo.setResidenceAddressDetail(employee.getResidenceAddressDetail());
        vo.setResidencePostalCode(employee.getResidencePostalCode());
        
        // 联系人信息
        vo.setMailingAddress(employee.getMailingAddress());
        vo.setEmergencyContactName(employee.getEmergencyContactName());
        vo.setEmergencyContactPhone(employee.getEmergencyContactPhone());
        vo.setEmergencyContactAddress(employee.getEmergencyContactAddress());
        
        // 工作信息
        vo.setDeptId(employee.getDeptId());  // ✅ 只映射 deptId，不映射 departmentId
        vo.setPositionId(employee.getPositionId());
        vo.setSupervisorId(employee.getSupervisorId());
        vo.setHireDate(employee.getHireDate());
        vo.setEmploymentType(employee.getEmploymentType());
        vo.setStatus(employee.getStatus());
        vo.setResignDate(employee.getResignDate());
        vo.setWorkLocation(employee.getWorkLocation());
        
        // 学历信息
        vo.setEducation(employee.getEducation());
        vo.setMaritalStatus(employee.getMaritalStatus());
        vo.setGraduationSchool(employee.getGraduationSchool());
        vo.setGraduationDate(employee.getGraduationDate());
        vo.setMajor(employee.getMajor());
        
        // 系统信息
        vo.setRemark(employee.getRemark());
        vo.setCreateTime(employee.getCreateTime());
        vo.setUpdateTime(employee.getUpdateTime());
        
        // ===== 派生字段计算 =====
        
        // 计算 age（派生字段）
        if (employee.getBirthDate() != null) {
            LocalDate birthDate = employee.getBirthDate();
            LocalDate now = LocalDate.now();
            vo.setAge(Period.between(birthDate, now).getYears());
        } else {
            vo.setAge(null);
        }
        
        // 注入枚举 label
        vo.setGenderName(EmployeeEnums.Gender.labelOf(employee.getGender()));
        vo.setEmploymentTypeName(EmployeeEnums.EmploymentType.labelOf(employee.getEmploymentType()));
        vo.setStatusName(EmployeeEnums.EmployeeStatus.labelOf(employee.getStatus()));
        vo.setEducationName(EmployeeEnums.Education.labelOf(employee.getEducation()));
        vo.setMaritalStatusName(EmployeeEnums.MaritalStatus.labelOf(employee.getMaritalStatus()));
        
        // ===== 防污染护栏（dev-only，仅日志，不阻断）=====
        checkVOFieldViolation(vo);
        
        return vo;
    }
    
    /**
     * 防污染护栏：检查 VO 是否包含禁止字段（仅日志，不阻断流程）
     * 
     * 目的：防止未来有人在 EmployeeVO 中重新添加 departmentId / idCardNo 等禁止字段
     * 策略：仅记录 error 日志，不影响正常返回
     * 
     * @param vo EmployeeVO 对象
     */
    private void checkVOFieldViolation(EmployeeVO vo) {
        try {
            // 将 VO 转换为 JSON 字符串
            String json = objectMapper.writeValueAsString(vo);
            
            // 检查是否包含禁止字段
            if (json.contains("\"departmentId\"")) {
                log.error("[EmployeeVO violation] forbidden field detected: departmentId (应使用 deptId)");
            }
            if (json.contains("\"idCardNo\"")) {
                log.error("[EmployeeVO violation] forbidden field detected: idCardNo (应使用 idCard)");
            }
            if (json.contains("\"dept_id\"") || json.contains("\"employment_type\"") || json.contains("\"hire_date\"")) {
                log.error("[EmployeeVO violation] forbidden field detected: 下划线命名字段 (应使用驼峰命名)");
            }
        } catch (Exception e) {
            // JSON 序列化失败，静默忽略（不影响正常流程）
            log.debug("VO 字段检查失败（JSON 序列化异常）：{}", e.getMessage());
        }
    }
    
    /**
     * 应用排序规则（白名单 + 防注入）
     * 
     * 排序白名单：id, employeeNo, name, hireDate, createTime
     * 排序方向：asc / desc（大小写不敏感）
     * 默认：id asc（保持稳定）
     * 
     * @param wrapper 查询条件包装器
     * @param sortField 排序字段
     * @param sortOrder 排序方向
     */
    private void applySort(
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Employee> wrapper,
            String sortField,
            String sortOrder) {
        
        // 标准化排序方向（默认 asc）
        boolean isAsc = true;
        if (sortOrder != null && "desc".equalsIgnoreCase(sortOrder.trim())) {
            isAsc = false;
        }
        
        // 排序字段白名单映射（使用 switch + 方法引用，防 SQL 注入）
        if (sortField != null && !sortField.trim().isEmpty()) {
            String field = sortField.trim();
            switch (field) {
                case "id":
                    wrapper.orderBy(true, isAsc, Employee::getId);
                    return;
                case "employeeNo":
                    wrapper.orderBy(true, isAsc, Employee::getEmployeeNo);
                    return;
                case "name":
                    wrapper.orderBy(true, isAsc, Employee::getName);
                    return;
                case "hireDate":
                    wrapper.orderBy(true, isAsc, Employee::getHireDate);
                    return;
                case "createTime":
                    wrapper.orderBy(true, isAsc, Employee::getCreateTime);
                    return;
                case "deptId":
                    wrapper.orderBy(true, isAsc, Employee::getDeptId);
                    return;
                case "positionId":
                    wrapper.orderBy(true, isAsc, Employee::getPositionId);
                    return;
                case "age":
                    // 年龄排序：age asc（年轻在前）=> birthDate desc；age desc（年长在前）=> birthDate asc
                    wrapper.orderBy(true, !isAsc, Employee::getBirthDate);
                    return;
                default:
                    // 非白名单字段，记录日志并使用默认排序
                    log.warn("[排序白名单] 非法排序字段: {}，使用默认排序 id asc", field);
                    wrapper.orderByAsc(Employee::getId);
                    return;
            }
        }
        
        // sortField 为空或空白，使用默认排序
        wrapper.orderByAsc(Employee::getId);
    }
}

