package com.hrms.core.employeeevent.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
     * 查询员工异动事件列表（不分页）
     * @param employeeId 员工ID
     * @return 异动事件列表
     */
    List<EmployeeEventVO> listEvents(Long employeeId);
    
    /**
     * 查询员工异动事件列表（分页）
     * @param employeeId 员工ID
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @return 分页结果
     */
    Page<EmployeeEventVO> listEventsPage(Long employeeId, Integer pageNum, Integer pageSize);
}
