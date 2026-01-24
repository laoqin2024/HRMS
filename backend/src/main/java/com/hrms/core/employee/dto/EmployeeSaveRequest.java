package com.hrms.core.employee.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;
import java.time.LocalDate;

/**
 * 员工保存请求 DTO
 * 用于新增/编辑员工接口的入参
 * 确保类型安全，避免 String 污染
 */
@Data
public class EmployeeSaveRequest {
    private Long id;
    private String employeeNo;
    private String name;
    private Integer gender; // 性别：0-未知，1-男，2-女
    // 入参兼容：允许前端传 idCardNo，自动映射到 idCard
    @JsonAlias({"idCardNo"})
    private String idCard;
    private LocalDate birthDate;
    private String phone;
    private String email;
    private String address;
    
    // 户籍信息
    private String hukouProvince;
    private String hukouCity;
    private String hukouDistrict;
    private String hukouAddressDetail;
    private String hukouPostalCode;
    
    // 现居信息
    private String residenceProvince;
    private String residenceCity;
    private String residenceDistrict;
    private String residenceAddressDetail;
    private String residencePostalCode;
    
    // 邮寄与紧急联系人
    private String mailingAddress;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactAddress;
    
    // 工作信息（内部使用 deptId，映射到 Entity.deptId）
    // 入参兼容：允许前端传 departmentId，自动映射到 deptId
    @JsonAlias({"departmentId"})
    private Long deptId;
    private Long positionId;
    private Long supervisorId;
    private LocalDate hireDate;
    private Integer employmentType; // 用工类型：1-全职，2-兼职，3-实习，4-外包，5-劳务派遣
    private Integer status; // 员工状态：1-在职，2-试用，3-停薪留职，4-离职
    private LocalDate resignDate;
    private String workLocation;
    
    // 学历信息
    private Integer education;
    private Integer maritalStatus;
    private String graduationSchool;
    private LocalDate graduationDate;
    private String major;
    
    private String remark;
}
