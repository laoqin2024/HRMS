package com.hrms.core.employeeevent.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrms.core.common.Result;
import com.hrms.core.employeeevent.dto.EmployeeEventCreateRequest;
import com.hrms.core.employeeevent.dto.EmployeeEventVO;
import com.hrms.core.employeeevent.service.EmployeeEventService;
import jakarta.servlet.http.HttpServletResponse;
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
     * 查询员工异动事件列表（支持分页）
     * 
     * 分页策略（符合项目铁律）：
     * - Body 只返回 List<EmployeeEventVO>
     * - 分页信息通过 HTTP Header 返回（X-Total-Count、X-Page-Num、X-Page-Size）
     * - 不传分页参数：返回全部数据（向后兼容）
     * - 传分页参数：返回分页数据
     */
    @GetMapping("/list")
    public Result<List<EmployeeEventVO>> listEvents(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            HttpServletResponse response) {
        try {
            List<EmployeeEventVO> records;
            
            // 兼容策略：任一分页参数为 null 则不分页
            if (pageNum == null || pageSize == null) {
                // 不分页：返回全部数据（向后兼容旧调用）
                records = employeeEventService.listEvents(employeeId);
            } else {
                // 分页查询
                
                // 参数校验
                if (pageNum < 1) {
                    pageNum = 1;
                }
                if (pageSize < 1 || pageSize > 100) {
                    pageSize = 10;
                }
                
                // 执行分页查询
                Page<EmployeeEventVO> page = employeeEventService.listEventsPage(employeeId, pageNum, pageSize);
                records = page.getRecords();
                
                // 分页信息放 Header（符合项目铁律）
                response.setHeader("X-Total-Count", String.valueOf(page.getTotal()));
                response.setHeader("X-Page-Num", String.valueOf(pageNum));
                response.setHeader("X-Page-Size", String.valueOf(pageSize));
            }
            
            // Body 只返回 List（符合项目铁律）
            return Result.success(records);
        } catch (Exception e) {
            return Result.error(500, "查询异动事件失败：" + e.getMessage());
        }
    }
}
