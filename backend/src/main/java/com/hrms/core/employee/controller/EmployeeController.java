package com.hrms.core.employee.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrms.core.common.Result;
import com.hrms.core.common.util.ApiFieldWhitelistGuard;
import com.hrms.core.employee.contract.EmployeeFieldContract;
import com.hrms.core.employee.dto.EmployeeVO;
import com.hrms.core.employee.dto.EmployeeSaveRequest;
import com.hrms.core.employee.service.EmployeeService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/employee")
public class EmployeeController {

    private static final Logger log = LoggerFactory.getLogger(EmployeeController.class);
    
    @Autowired
    private EmployeeService employeeService;
    
    @Autowired
    private Environment environment;

    /**
     * 员工列表（返回 VO，包含计算字段 age）
     * 
     * 分页策略（符合《HRMS稳态开发10条铁律》第5条）：
     * - Body 只返回 List<EmployeeVO>
     * - 分页信息通过 HTTP Header 返回（X-Total-Count、X-Page-Num、X-Page-Size）
     * - 不传参数：返回全部数据（向后兼容）
     * - 传参数：返回分页数据
     * 
     * 防回归护栏：开发环境下检查响应中是否包含禁止字段（从 EmployeeFieldContract 读取）
     */
    @GetMapping("/list")
    public Result<List<EmployeeVO>> list(
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) Long positionId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer employmentType,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder,
            HttpServletResponse response) {
        
        List<EmployeeVO> records;
        
        // 兼容策略：任一分页参数为 null 则不分页
        if (pageNum == null || pageSize == null) {
            // 不分页：返回全部数据
            records = employeeService.listVO();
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
            Page<EmployeeVO> page = employeeService.listVOPage(
                    pageNum, pageSize,
                    name, deptId, positionId, status, employmentType,
                    sortField, sortOrder
            );
            records = page.getRecords();
            
            // 分页信息放 Header（符合铁律第5条）
            response.setHeader("X-Total-Count", String.valueOf(page.getTotal()));
            response.setHeader("X-Page-Num", String.valueOf(pageNum));
            response.setHeader("X-Page-Size", String.valueOf(pageSize));
        }
        
        // ===== 接口字段白名单护栏（从 SSOT 读取规则）=====
        try {
            Set<String> forbiddenKeys = EmployeeFieldContract.forbiddenKeys();
            ApiFieldWhitelistGuard.assertNoForbiddenKeys(records, forbiddenKeys, "/employee/list", environment);
        } catch (IllegalStateException e) {
            // 开发环境检测到禁止字段，返回 500 错误
            log.error("[接口字段白名单护栏] /employee/list 检测到禁止字段：{}", e.getMessage());
            return Result.error(500, "EmployeeVO contains forbidden fields, check mapping");
        }
        
        // Body 只返回 List（符合铁律第5条）
        return Result.success(records);
    }

    /**
     * 员工详情（返回 VO，包含计算字段 age）
     * 
     * 防回归护栏：开发环境下检查响应中是否包含禁止字段（从 EmployeeFieldContract 读取）
     */
    @GetMapping("/{id}")
    public Result<EmployeeVO> getById(@PathVariable Long id) {
        EmployeeVO employee = employeeService.getVOById(id);
        
        // ===== 接口字段白名单护栏（从 SSOT 读取规则）=====
        try {
            Set<String> forbiddenKeys = EmployeeFieldContract.forbiddenKeys();
            ApiFieldWhitelistGuard.assertNoForbiddenKeys(employee, forbiddenKeys, "/employee/" + id, environment);
        } catch (IllegalStateException e) {
            // 开发环境检测到禁止字段，返回 500 错误
            log.error("[接口字段白名单护栏] /employee/{} 检测到禁止字段：{}", id, e.getMessage());
            return Result.error(500, "EmployeeVO contains forbidden fields, check mapping");
        }
        
        return Result.success(employee);
    }

    /**
     * 新增/更新员工（入参使用 DTO，确保类型安全）
     */
    @PostMapping
    public Result<String> save(@RequestBody EmployeeSaveRequest request) {
        // ===== 步骤 1：枚举字段校验 =====
        String validationError = validateEnumFields(request);
        if (validationError != null) {
            return Result.error(400, validationError);
        }
        
        // ===== 步骤 2：执行业务逻辑 =====
        // 按 id 分流：id 为 null 则新增，否则更新
        if (request.getId() == null) {
            employeeService.saveEmployee(request);
            return Result.success("保存成功");
        } else {
            employeeService.updateEmployee(request);
            return Result.success("更新成功");
        }
    }

    /**
     * 更新员工（入参使用 DTO，确保类型安全）
     */
    @PutMapping
    public Result<String> update(@RequestBody EmployeeSaveRequest request) {
        // ===== 步骤 1：枚举字段校验 =====
        String validationError = validateEnumFields(request);
        if (validationError != null) {
            return Result.error(400, validationError);
        }
        
        // ===== 步骤 2：执行业务逻辑 =====
        // 开发环境诊断日志
        log.info("[employee update req] id={}, deptId={}, positionId={}, supervisorId={}, hireDate={}, employmentType={}, status={}, workLocation={}, emergencyContactName={}, emergencyContactPhone={}, emergencyContactAddress={}", 
            request.getId(), request.getDeptId(), request.getPositionId(), request.getSupervisorId(), 
            request.getHireDate(), request.getEmploymentType(), request.getStatus(), request.getWorkLocation(),
            request.getEmergencyContactName(), request.getEmergencyContactPhone(), request.getEmergencyContactAddress());
        
        employeeService.updateEmployee(request);
        return Result.success("更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        employeeService.removeById(id);
        return Result.success("删除成功");
    }
    
    /**
     * 校验枚举字段合法性 + 业务规则校验
     * @return 错误信息，null 表示校验通过
     */
    private String validateEnumFields(EmployeeSaveRequest request) {
        // 校验 gender（非空时必须在 0,1,2 范围内）
        if (request.getGender() != null) {
            if (request.getGender() < 0 || request.getGender() > 2) {
                return "性别字段非法：必须为 0(未知)、1(男) 或 2(女)";
            }
        }
        
        // 校验 employmentType（非空时必须在 1,2,3,4,5 范围内）
        if (request.getEmploymentType() != null) {
            if (request.getEmploymentType() < 1 || request.getEmploymentType() > 5) {
                return "用工类型字段非法：必须为 1(全职)、2(兼职)、3(实习)、4(外包) 或 5(劳务派遣)";
            }
        }
        
        // 校验 status（非空时必须在 1,2,3,4 范围内）
        if (request.getStatus() != null) {
            if (request.getStatus() < 1 || request.getStatus() > 4) {
                return "员工状态字段非法：必须为 1(在职)、2(试用)、3(停薪留职) 或 4(离职)";
            }
            
            // 业务规则：status=4(离职) 时要求 resignDate 非空
            if (request.getStatus() == 4 && request.getResignDate() == null) {
                return "员工状态为离职时，离职日期不能为空";
            }
            
            // 业务规则：非离职状态时 resignDate 必须为空
            if (request.getStatus() != 4 && request.getResignDate() != null) {
                return "员工状态为非离职时，离职日期必须为空";
            }
        }
        
        // 校验 education（非空时必须在 0..6 范围内）
        if (request.getEducation() != null) {
            if (request.getEducation() < 0 || request.getEducation() > 6) {
                return "学历字段非法：必须为 0(未知)、1(初中及以下)、2(高中/中专)、3(大专)、4(本科)、5(硕士) 或 6(博士)";
            }
        }
        
        // 校验 maritalStatus（非空时必须在 0..4 范围内）
        if (request.getMaritalStatus() != null) {
            if (request.getMaritalStatus() < 0 || request.getMaritalStatus() > 4) {
                return "婚姻状况字段非法：必须为 0(未知)、1(未婚)、2(已婚)、3(离异) 或 4(丧偶)";
            }
        }
        
        return null; // 校验通过
    }
}

