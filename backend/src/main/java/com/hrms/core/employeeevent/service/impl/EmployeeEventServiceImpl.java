package com.hrms.core.employeeevent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrms.core.employee.entity.Employee;
import com.hrms.core.employee.mapper.EmployeeMapper;
import com.hrms.core.employeeevent.dto.EmployeeEventCreateRequest;
import com.hrms.core.employeeevent.dto.EmployeeEventVO;
import com.hrms.core.employeeevent.entity.EmployeeEvent;
import com.hrms.core.employeeevent.mapper.EmployeeEventMapper;
import com.hrms.core.employeeevent.service.EmployeeEventService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EmployeeEventServiceImpl implements EmployeeEventService {
    
    @Autowired
    private EmployeeEventMapper employeeEventMapper;
    
    @Autowired
    private EmployeeMapper employeeMapper;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createEvent(EmployeeEventCreateRequest request, Long operatorId) {
        // 1. 验证参数
        if (request.getEmployeeId() == null) {
            throw new IllegalArgumentException("员工ID不能为空");
        }
        if (request.getEventType() == null || request.getEventType() < 1 || request.getEventType() > 3) {
            throw new IllegalArgumentException("事件类型非法，必须为1(入职)/2(调岗)/3(离职)");
        }
        if (request.getEffectiveDate() == null) {
            throw new IllegalArgumentException("生效日期不能为空");
        }
        
        // 2. 查询员工当前信息
        Employee employee = employeeMapper.selectById(request.getEmployeeId());
        if (employee == null) {
            throw new IllegalArgumentException("员工不存在，ID: " + request.getEmployeeId());
        }
        
        // 3. 组装 beforeSnapshot
        String beforeSnapshot = buildSnapshot(
            employee.getDeptId(),
            employee.getPositionId(),
            employee.getStatus(),
            employee.getHireDate(),
            employee.getResignDate() // 从 employee 获取当前离职日期
        );
        
        // 4. 组装 afterSnapshot（根据 eventType 决定）
        Long afterDeptId = employee.getDeptId();
        Long afterPositionId = employee.getPositionId();
        Integer afterStatus = employee.getStatus();
        java.time.LocalDate afterHireDate = employee.getHireDate();
        java.time.LocalDate afterResignDate = null;
        
        if (request.getEventType() == 1) {
            // 入职：更新 hireDate, status=1(在职), departmentId, positionId
            afterHireDate = request.getAfterHireDate() != null ? request.getAfterHireDate() : request.getEffectiveDate();
            afterStatus = 1; // 在职
            if (request.getAfterDepartmentId() != null) {
                afterDeptId = request.getAfterDepartmentId();
            }
            if (request.getAfterPositionId() != null) {
                afterPositionId = request.getAfterPositionId();
            }
        } else if (request.getEventType() == 2) {
            // 调岗：更新 departmentId, positionId
            if (request.getAfterDepartmentId() != null) {
                afterDeptId = request.getAfterDepartmentId();
            }
            if (request.getAfterPositionId() != null) {
                afterPositionId = request.getAfterPositionId();
            }
            if (request.getAfterStatus() != null) {
                afterStatus = request.getAfterStatus();
            }
        } else if (request.getEventType() == 3) {
            // 离职：更新 status=4(离职), resignDate
            afterStatus = 4; // 离职
            // 若请求未提供 afterResignDate，则使用 effectiveDate
            afterResignDate = request.getAfterResignDate() != null ? request.getAfterResignDate() : request.getEffectiveDate();
        }
        
        String afterSnapshot = buildSnapshot(afterDeptId, afterPositionId, afterStatus, afterHireDate, afterResignDate);
        
        // 5. 插入异动事件记录
        EmployeeEvent event = new EmployeeEvent();
        event.setEmployeeId(request.getEmployeeId());
        event.setEventType(request.getEventType());
        event.setEffectiveDate(request.getEffectiveDate());
        event.setBeforeSnapshot(beforeSnapshot);
        event.setAfterSnapshot(afterSnapshot);
        event.setReason(request.getReason());
        event.setRemark(request.getRemark());
        event.setOperatorId(operatorId);
        event.setCreateTime(LocalDateTime.now());
        event.setUpdateTime(LocalDateTime.now());
        employeeEventMapper.insert(event);
        
        // 6. 同步更新 sys_employee 当前字段
        Employee updateEmployee = new Employee();
        updateEmployee.setId(request.getEmployeeId());
        
        if (request.getEventType() == 1) {
            // 入职
            updateEmployee.setHireDate(afterHireDate);
            updateEmployee.setStatus(afterStatus);
            updateEmployee.setDeptId(afterDeptId);
            updateEmployee.setPositionId(afterPositionId);
        } else if (request.getEventType() == 2) {
            // 调岗
            updateEmployee.setDeptId(afterDeptId);
            updateEmployee.setPositionId(afterPositionId);
            if (request.getAfterStatus() != null) {
                updateEmployee.setStatus(afterStatus);
            }
        } else if (request.getEventType() == 3) {
            // 离职：同步更新 status 和 resignDate
            updateEmployee.setStatus(afterStatus);
            updateEmployee.setResignDate(afterResignDate);
        }
        
        updateEmployee.setUpdateTime(LocalDateTime.now());
        employeeMapper.updateById(updateEmployee);
    }
    
    @Override
    public List<EmployeeEventVO> listEvents(Long employeeId) {
        LambdaQueryWrapper<EmployeeEvent> wrapper = new LambdaQueryWrapper<>();
        if (employeeId != null) {
            wrapper.eq(EmployeeEvent::getEmployeeId, employeeId);
        }
        wrapper.orderByDesc(EmployeeEvent::getEffectiveDate)
               .orderByDesc(EmployeeEvent::getCreateTime);
        
        List<EmployeeEvent> events = employeeEventMapper.selectList(wrapper);
        
        return events.stream().map(this::convertToVO).collect(Collectors.toList());
    }
    
    @Override
    public Page<EmployeeEventVO> listEventsPage(Long employeeId, Integer pageNum, Integer pageSize) {
        // 1. 构造分页对象
        Page<EmployeeEvent> page = new Page<>(pageNum, pageSize);
        
        // 2. 构造查询条件
        LambdaQueryWrapper<EmployeeEvent> wrapper = new LambdaQueryWrapper<>();
        if (employeeId != null) {
            wrapper.eq(EmployeeEvent::getEmployeeId, employeeId);
        }
        // 排序：生效日期降序 -> 创建时间降序（稳定排序）
        wrapper.orderByDesc(EmployeeEvent::getEffectiveDate)
               .orderByDesc(EmployeeEvent::getCreateTime);
        
        // 3. 分页查询
        Page<EmployeeEvent> eventPage = employeeEventMapper.selectPage(page, wrapper);
        
        // 4. 转换为 VO
        List<EmployeeEventVO> voList = eventPage.getRecords().stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        
        // 5. 构造返回结果
        Page<EmployeeEventVO> voPage = new Page<>(pageNum, pageSize);
        voPage.setTotal(eventPage.getTotal());
        voPage.setRecords(voList);
        
        return voPage;
    }
    
    /**
     * 转换为 VO（复用逻辑）
     */
    private EmployeeEventVO convertToVO(EmployeeEvent event) {
        EmployeeEventVO vo = new EmployeeEventVO();
        BeanUtils.copyProperties(event, vo);
        
        // 设置事件类型名称
        vo.setEventTypeName(getEventTypeName(event.getEventType()));
        
        // 查询员工信息
        Employee employee = employeeMapper.selectById(event.getEmployeeId());
        if (employee != null) {
            vo.setEmployeeName(employee.getName());
            vo.setEmployeeNo(employee.getEmployeeNo());
        }
        
        return vo;
    }
    
    /**
     * 构建快照 JSON 字符串（简单拼接，不引入 JSON 库）
     */
    private String buildSnapshot(Long deptId, Long positionId, Integer status, 
                                  java.time.LocalDate hireDate, java.time.LocalDate resignDate) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"deptId\":").append(deptId != null ? deptId : "null").append(",");
        sb.append("\"positionId\":").append(positionId != null ? positionId : "null").append(",");
        sb.append("\"status\":").append(status != null ? status : "null").append(",");
        sb.append("\"hireDate\":\"").append(hireDate != null ? hireDate.toString() : "").append("\",");
        sb.append("\"resignDate\":\"").append(resignDate != null ? resignDate.toString() : "").append("\"");
        sb.append("}");
        return sb.toString();
    }
    
    /**
     * 获取事件类型名称
     */
    private String getEventTypeName(Integer eventType) {
        if (eventType == null) return "未知";
        switch (eventType) {
            case 1: return "入职";
            case 2: return "调岗";
            case 3: return "离职";
            default: return "未知";
        }
    }
}
