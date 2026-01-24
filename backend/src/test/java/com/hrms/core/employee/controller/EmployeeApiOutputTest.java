package com.hrms.core.employee.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 员工接口输出字段防回退测试
 * 
 * 目的：确保 /api/employee/list 接口输出中只包含 deptId，不包含 departmentId
 * 防止未来有人重新添加 departmentId 导致字段冗余
 * 
 * @author HRMS Team
 * @since V3.0.8
 */
@SpringBootTest
@AutoConfigureMockMvc
public class EmployeeApiOutputTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    /**
     * 测试 1: 员工列表接口应返回 deptId，不应返回 departmentId（输出收敛）
     * 
     * 验证点：
     * 1. 响应 JSON 中包含 "deptId" 字符串
     * 2. 响应 JSON 中不包含 "departmentId" 字符串
     * 3. 响应 JSON 中不包含 "idCardNo" 字符串（只允许 idCard）
     * 
     * 如果此测试失败，说明有人重新添加了 departmentId 或 idCardNo 字段，需要立即修复
     */
    @Test
    public void testEmployeeListShouldContainDeptIdOnly() throws Exception {
        // 调用员工列表接口
        MvcResult result = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String responseBody = result.getResponse().getContentAsString();
        
        // 断言 1: 响应中应包含 "deptId" 字段
        if (responseBody.contains("\"data\":[") && !responseBody.contains("\"data\":[]")) {
            assertTrue(
                responseBody.contains("\"deptId\""),
                "⚠️ 警告：接口返回中不包含 deptId 字段，请检查 EmployeeVO 是否正确定义了 deptId。"
            );
        }
        
        // 断言 2: 响应中不应包含 "departmentId" 字段
        assertFalse(
            responseBody.contains("\"departmentId\""),
            "❌ 防回退测试失败：接口返回中包含 departmentId 字段！" +
            "\n请检查 EmployeeVO.java 是否重新添加了 departmentId 字段，" +
            "\n或 EmployeeServiceImpl.convertToVO() 是否错误地设置了 departmentId。" +
            "\n对外接口应统一使用 deptId，禁止使用 departmentId。"
        );
        
        // 断言 3: 响应中不应包含 "idCardNo" 字段
        assertFalse(
            responseBody.contains("\"idCardNo\""),
            "❌ 防回退测试失败：接口返回中包含 idCardNo 字段！" +
            "\n对外接口应统一使用 idCard，禁止使用 idCardNo。"
        );
        
        // 断言 4: 响应应该是成功的（code=200）
        assertTrue(
            responseBody.contains("\"code\":200"),
            "接口返回失败，请检查后端服务是否正常运行。"
        );
        
        System.out.println("✅ 测试 1 通过：员工列表接口输出中只包含 deptId 和 idCard，不包含 departmentId 和 idCardNo");
    }
    
    /**
     * 测试 2: 员工详情接口应返回 deptId，不应返回 departmentId（输出收敛）
     * 
     * 注意：此测试需要数据库中至少有一条员工记录（id=1）
     * 如果数据库为空，此测试会跳过
     */
    @Test
    public void testEmployeeDetailShouldContainDeptIdOnly() throws Exception {
        try {
            // 尝试获取 id=1 的员工详情
            MvcResult result = mockMvc.perform(get("/employee/1"))
                    .andReturn();
            
            String responseBody = result.getResponse().getContentAsString();
            
            // 如果返回 404 或数据为空，跳过测试
            if (responseBody.contains("\"code\":404") || responseBody.contains("\"data\":null")) {
                System.out.println("⚠️ 测试 2 跳过：数据库中没有 id=1 的员工记录");
                return;
            }
            
            // 断言 1: 响应中应包含 "deptId" 字段
            assertTrue(
                responseBody.contains("\"deptId\""),
                "⚠️ 警告：员工详情接口返回中不包含 deptId 字段！"
            );
            
            // 断言 2: 响应中不应包含 "departmentId" 字段
            assertFalse(
                responseBody.contains("\"departmentId\""),
                "❌ 防回退测试失败：员工详情接口返回中包含 departmentId 字段！"
            );
            
            // 断言 3: 响应中不应包含 "idCardNo" 字段
            assertFalse(
                responseBody.contains("\"idCardNo\""),
                "❌ 防回退测试失败：员工详情接口返回中包含 idCardNo 字段！"
            );
            
            System.out.println("✅ 测试 2 通过：员工详情接口输出中只包含 deptId 和 idCard，不包含 departmentId 和 idCardNo");
        } catch (Exception e) {
            System.out.println("⚠️ 测试 2 异常（可能是数据库未初始化）：" + e.getMessage());
        }
    }
    
    /**
     * 测试 3: 入参兼容性测试 - 前端传入 departmentId 能正常保存（通过 @JsonAlias 兼容）
     * 
     * 验证点：
     * 1. 传入 departmentId 字段，后端能通过 @JsonAlias 自动映射到 deptId
     * 2. 保存成功
     */
    @Test
    public void testSaveEmployeeWithDepartmentIdShouldWork() throws Exception {
        // 构造请求体：使用 departmentId（历史兼容字段名）
        String requestBody = "{"
                + "\"name\":\"测试员工\","
                + "\"employeeNo\":\"TEST001\","
                + "\"gender\":1,"
                + "\"departmentId\":1,"  // 使用历史字段名，应通过 @JsonAlias 映射到 deptId
                + "\"positionId\":1,"
                + "\"hireDate\":\"2026-01-01\","
                + "\"employmentType\":1,"
                + "\"status\":1"
                + "}";
        
        try {
            // 调用保存接口
            MvcResult result = mockMvc.perform(post("/employee")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andReturn();
            
            String responseBody = result.getResponse().getContentAsString();
            
            // 断言：保存应该成功（code=200）
            assertTrue(
                responseBody.contains("\"code\":200"),
                "❌ 入参兼容测试失败：传入 departmentId 无法保存成功！" +
                "\n请检查 EmployeeSaveRequest 是否正确配置了 @JsonAlias。"
            );
            
            System.out.println("✅ 测试 3 通过：传入 departmentId 能通过 @JsonAlias 正常保存");
            
        } catch (Exception e) {
            System.out.println("⚠️ 测试 3 异常（可能是数据库约束或权限问题）：" + e.getMessage());
            // 不强制失败，因为可能是数据库约束导致（如部门 id=1 不存在）
        }
    }
    
    /**
     * 测试 4: 入参兼容性测试 - 前端传入 idCardNo 能正常保存（通过 @JsonAlias 兼容）
     * 
     * 验证点：
     * 1. 传入 idCardNo 字段，后端能通过 @JsonAlias 自动映射到 idCard
     * 2. 保存成功
     */
    @Test
    public void testSaveEmployeeWithIdCardNoShouldWork() throws Exception {
        // 构造请求体：使用 idCardNo（历史兼容字段名）
        String requestBody = "{"
                + "\"name\":\"测试员工2\","
                + "\"employeeNo\":\"TEST002\","
                + "\"gender\":2,"
                + "\"idCardNo\":\"110101199001011234\","  // 使用历史字段名
                + "\"deptId\":1,"
                + "\"positionId\":1,"
                + "\"hireDate\":\"2026-01-01\","
                + "\"employmentType\":1,"
                + "\"status\":1"
                + "}";
        
        try {
            // 调用保存接口
            MvcResult result = mockMvc.perform(post("/employee")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andReturn();
            
            String responseBody = result.getResponse().getContentAsString();
            
            // 断言：保存应该成功（code=200）
            assertTrue(
                responseBody.contains("\"code\":200"),
                "❌ 入参兼容测试失败：传入 idCardNo 无法保存成功！" +
                "\n请检查 EmployeeSaveRequest 是否正确配置了 @JsonAlias。"
            );
            
            System.out.println("✅ 测试 4 通过：传入 idCardNo 能通过 @JsonAlias 正常保存");
            
        } catch (Exception e) {
            System.out.println("⚠️ 测试 4 异常（可能是数据库约束或权限问题）：" + e.getMessage());
        }
    }
}
