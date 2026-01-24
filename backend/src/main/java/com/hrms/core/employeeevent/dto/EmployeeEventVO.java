package com.hrms.core.employeeevent.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 员工异动事件返回 VO
 */
@Data
public class EmployeeEventVO {
    private Long id;
    private Long employeeId;
    private String employeeName; // 员工姓名（关联查询）
    private String employeeNo; // 员工编号（关联查询）
    private Integer eventType;
    private String eventTypeName; // 事件类型名称
    private LocalDate effectiveDate;
    private String beforeSnapshot;
    private String afterSnapshot;
    private String reason;
    private String remark;
    private Long operatorId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
