package com.hrms.core.employeeevent.controller;

import com.hrms.core.common.Result;
import com.hrms.core.employeeevent.dto.EmployeeEventCreateRequest;
import com.hrms.core.employeeevent.dto.EmployeeEventVO;
import com.hrms.core.employeeevent.service.EmployeeEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 员工异动事件控制器
 */
@RestController
@RequestMapping("/employee/event")
public class EmployeeEventController {
    
    @Autowired
    private EmployeeEventService employeeEventService;
    
    /**
     * 创建员工异动事件
     */
    @PostMapping
    public Result<String> createEvent(@RequestBody EmployeeEventCreateRequest request) {
        try {
            // TODO: 从当前登录用户获取 operatorId，这里暂时传 null
            Long operatorId = null; // 实际应从 SecurityContext 或 Session 获取
            employeeEventService.createEvent(request, operatorId);
            return Result.success("异动事件创建成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "创建异动事件失败：" + e.getMessage());
        }
    }
    
    /**
     * 查询员工异动事件列表
     */
    @GetMapping("/list")
    public Result<List<EmployeeEventVO>> listEvents(@RequestParam(required = false) Long employeeId) {
        try {
            List<EmployeeEventVO> events = employeeEventService.listEvents(employeeId);
            return Result.success(events);
        } catch (Exception e) {
            return Result.error(500, "查询异动事件失败：" + e.getMessage());
        }
    }
}
