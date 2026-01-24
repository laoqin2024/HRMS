package com.hrms.core.employeeevent.service;

import com.hrms.core.employeeevent.dto.EmployeeEventCreateRequest;
import com.hrms.core.employeeevent.dto.EmployeeEventVO;
import java.util.List;

public interface EmployeeEventService {
    /**
     * 创建员工异动事件
     * @param request 异动请求
     * @param operatorId 操作人ID
     */
    void createEvent(EmployeeEventCreateRequest request, Long operatorId);
    
    /**
     * 查询员工异动事件列表
     * @param employeeId 员工ID
     * @return 异动事件列表
     */
    List<EmployeeEventVO> listEvents(Long employeeId);
}
