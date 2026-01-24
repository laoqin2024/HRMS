package com.hrms.core.employee.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("sys_employee")
public class Employee {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("employee_no")
    private String employeeNo;
    private String name;
    private Integer gender;
    @TableField("birth_date")
    private LocalDate birthDate;
    @TableField("id_card")
    private String idCard;
    private String phone;
    private String email;
    private String address;
    @TableField("hukou_province")
    private String hukouProvince;
    @TableField("hukou_city")
    private String hukouCity;
    @TableField("hukou_district")
    private String hukouDistrict;
    @TableField("hukou_address_detail")
    private String hukouAddressDetail;
    @TableField("hukou_postal_code")
    private String hukouPostalCode;
    @TableField("residence_province")
    private String residenceProvince;
    @TableField("residence_city")
    private String residenceCity;
    @TableField("residence_district")
    private String residenceDistrict;
    @TableField("residence_address_detail")
    private String residenceAddressDetail;
    @TableField("residence_postal_code")
    private String residencePostalCode;
    @TableField("mailing_address")
    private String mailingAddress;
    @TableField("emergency_contact_name")
    private String emergencyContactName;
    @TableField("emergency_contact_phone")
    private String emergencyContactPhone;
    @TableField("emergency_contact_address")
    private String emergencyContactAddress;
    @TableField("dept_id")
    private Long deptId;
    @TableField("position_id")
    private Long positionId;
    @TableField("supervisor_id")
    private Long supervisorId;
    @TableField("hire_date")
    private LocalDate hireDate;
    @TableField("employment_type")
    private Integer employmentType;
    private Integer status;
    @TableField("work_location")
    private String workLocation;
    @TableField("resign_date")
    private LocalDate resignDate;
    private Integer education;
    @TableField("marital_status")
    private Integer maritalStatus;
    @TableField("graduation_school")
    private String graduationSchool;
    @TableField("graduation_date")
    private LocalDate graduationDate;
    private String major;
    private String remark;
    @TableField("create_time")
    private LocalDateTime createTime;
    @TableField("update_time")
    private LocalDateTime updateTime;
}

