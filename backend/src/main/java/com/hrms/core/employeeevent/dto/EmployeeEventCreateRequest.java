package com.hrms.core.employeeevent.dto;

import lombok.Data;
import java.time.LocalDate;

/**
 * 员工异动事件创建请求
 */
@Data
public class EmployeeEventCreateRequest {
    private Long employeeId;
    private Integer eventType; // 1-入职，2-调岗，3-离职
    private LocalDate effectiveDate;
    
    // 变更后的字段（可选，根据 eventType 决定）
    private Long afterDepartmentId;
    private Long afterPositionId;
    private Integer afterStatus;
    private LocalDate afterHireDate;
    private LocalDate afterResignDate;
    private String afterWorkLocation;
    
    private String reason;
    private String remark;
}
