package com.hrms.core.employeeevent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 员工异动事件实体
 */
@Data
@TableName("sys_employee_event")
public class EmployeeEvent {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    @TableField("employee_id")
    private Long employeeId;
    
    @TableField("event_type")
    private Integer eventType; // 1-入职，2-调岗，3-离职
    
    @TableField("effective_date")
    private LocalDate effectiveDate;
    
    @TableField("before_snapshot")
    private String beforeSnapshot;
    
    @TableField("after_snapshot")
    private String afterSnapshot;
    
    private String reason;
    
    private String remark;
    
    @TableField("operator_id")
    private Long operatorId;
    
    @TableField("create_time")
    private LocalDateTime createTime;
    
    @TableField("update_time")
    private LocalDateTime updateTime;
}
