package com.hrms.core.employee.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 员工返回 VO（白名单字段）
 * 
 * ✅ 本 VO 为 Employee 对外接口字段白名单
 * ✅ 禁止出现 departmentId / idCardNo（已收敛为 deptId / idCard）
 * ✅ 新增字段必须走 VO 并补充映射与校验
 * 
 * 白名单策略：只允许以下字段输出，禁止新增任何非白名单字段
 * 
 * 禁止字段（黑名单）：
 * - departmentId（已收敛为 deptId）
 * - idCardNo（已收敛为 idCard）
 * - 任何下划线风格字段（dept_id, employment_type 等）
 * 
 * 变更流程：
 * 1. 在本 VO 中添加字段定义
 * 2. 在 EmployeeServiceImpl.convertToVO() 中添加显式映射
 * 3. 更新 EmployeeApiWhitelistTest 测试
 * 4. 本地验证后提交
 * 
 * @see com.hrms.core.employee.service.impl.EmployeeServiceImpl#convertToVO
 * @see com.hrms.core.employee.contract.EmployeeFieldContract
 * @author HRMS Team
 * @since V3.0.9
 */
@Data
public class EmployeeVO {
    // ===== 基础信息 =====
    private Long id;
    private String employeeNo;
    private String name;
    private Integer gender;
    private String genderName; // 性别名称（枚举 label）
    private LocalDate birthDate;
    private Integer age; // 派生字段，由 birthDate 计算
    private String idCard; // ✅ 白名单字段（禁止 idCardNo）
    private String phone;
    private String email;
    private String address;
    
    // ===== 户籍信息 =====
    private String hukouProvince;
    private String hukouCity;
    private String hukouDistrict;
    private String hukouAddressDetail;
    private String hukouPostalCode;
    
    // ===== 现居信息 =====
    private String residenceProvince;
    private String residenceCity;
    private String residenceDistrict;
    private String residenceAddressDetail;
    private String residencePostalCode;
    
    // ===== 联系人信息 =====
    private String mailingAddress;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactAddress;
    
    // ===== 工作信息 =====
    private Long deptId; // ✅ 白名单字段（禁止 departmentId）
    private Long positionId;
    private Long supervisorId;
    private LocalDate hireDate;
    private Integer employmentType;
    private String employmentTypeName; // 用工类型名称（枚举 label）
    private Integer status;
    private String statusName; // 员工状态名称（枚举 label）
    private LocalDate resignDate;
    private String workLocation;
    
    // ===== 学历信息 =====
    private Integer education;
    private String educationName; // 学历名称（枚举 label）
    private Integer maritalStatus;
    private String maritalStatusName; // 婚姻状况名称（枚举 label）
    private String graduationSchool;
    private LocalDate graduationDate;
    private String major;
    
    // ===== 系统信息 =====
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
