package com.hrms.core.employee.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrms.core.employee.dto.EmployeeVO;
import com.hrms.core.employee.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Employee API 字段白名单测试
 * 
 * 目的：确保 EmployeeVO 不包含禁止字段（如 departmentId、idCardNo）
 * 策略：将 VO 序列化为 JSON，检查是否包含禁止字段
 * 
 * 一旦有人在 EmployeeVO 中重新引入 departmentId 或 idCardNo，此测试必挂
 * 
 * @author HRMS Team
 * @since V3.0.9
 */
@SpringBootTest
public class EmployeeApiWhitelistTest {
    
    @Autowired
    private EmployeeService employeeService;
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 禁止字段集合（黑名单）
     */
    private static final Set<String> FORBIDDEN_KEYS = Set.of(
        "departmentId",      // 已收敛为 deptId
        "idCardNo",          // 已收敛为 idCard
        "dept_id",           // 下划线风格
        "id_card",           // 下划线风格
        "employment_type",   // 下划线风格
        "hire_date",         // 下划线风格
        "birth_date"         // 下划线风格
    );
    
    /**
     * 测试 1：EmployeeVO 单个对象不包含禁止字段
     */
    @Test
    public void testEmployeeVOShouldNotContainForbiddenFields() throws Exception {
        // 构造一个 EmployeeVO 对象
        EmployeeVO vo = new EmployeeVO();
        vo.setId(1L);
        vo.setEmployeeNo("EMP001");
        vo.setName("测试员工");
        vo.setGender(1);
        vo.setGenderName("男");
        vo.setBirthDate(LocalDate.of(1990, 1, 1));
        vo.setAge(34);
        vo.setIdCard("110101199001011234");  // ✅ 使用 idCard
        vo.setPhone("13800138000");
        vo.setEmail("test@example.com");
        vo.setDeptId(1L);  // ✅ 使用 deptId
        vo.setPositionId(1L);
        vo.setHireDate(LocalDate.of(2020, 1, 1));
        vo.setEmploymentType(1);
        vo.setEmploymentTypeName("全职");
        vo.setStatus(1);
        vo.setStatusName("在职");
        
        // 将 VO 转换为 JSON 字符串
        String json = objectMapper.writeValueAsString(vo);
        
        System.out.println("EmployeeVO JSON: " + json);
        
        // 断言：JSON 中不应包含禁止字段
        for (String forbiddenKey : FORBIDDEN_KEYS) {
            assertFalse(
                json.contains("\"" + forbiddenKey + "\""),
                String.format(
                    "❌ 测试失败：EmployeeVO 包含禁止字段 '%s'\n" +
                    "请检查 EmployeeVO.java 是否重新添加了该字段。\n" +
                    "详见文档：docs/API_FIELD_WHITELIST_RULES.md",
                    forbiddenKey
                )
            );
        }
        
        // 断言：JSON 中应包含白名单字段
        assertTrue(json.contains("\"deptId\""), "EmployeeVO 应包含 deptId 字段");
        assertTrue(json.contains("\"idCard\""), "EmployeeVO 应包含 idCard 字段");
        
        System.out.println("✅ 测试 1 通过：EmployeeVO 不包含禁止字段");
    }
    
    /**
     * 测试 2：EmployeeVO 列表不包含禁止字段
     */
    @Test
    public void testEmployeeVOListShouldNotContainForbiddenFields() throws Exception {
        // 获取员工列表（如果数据库为空，跳过测试）
        List<EmployeeVO> list = employeeService.listVO();
        
        if (list == null || list.isEmpty()) {
            System.out.println("⚠️ 测试 2 跳过：数据库中没有员工记录");
            return;
        }
        
        // 将列表转换为 JSON 字符串
        String json = objectMapper.writeValueAsString(list);
        
        System.out.println("EmployeeVO List JSON (前 200 字符): " + json.substring(0, Math.min(200, json.length())));
        
        // 断言：JSON 中不应包含禁止字段
        for (String forbiddenKey : FORBIDDEN_KEYS) {
            assertFalse(
                json.contains("\"" + forbiddenKey + "\""),
                String.format(
                    "❌ 测试失败：EmployeeVO 列表包含禁止字段 '%s'\n" +
                    "请检查 EmployeeVO.java 是否重新添加了该字段，\n" +
                    "或 EmployeeServiceImpl.convertToVO() 是否使用了不安全的字段拷贝。\n" +
                    "详见文档：docs/API_FIELD_WHITELIST_RULES.md",
                    forbiddenKey
                )
            );
        }
        
        // 断言：JSON 中应包含白名单字段
        assertTrue(json.contains("\"deptId\""), "EmployeeVO 列表应包含 deptId 字段");
        assertTrue(json.contains("\"idCard\""), "EmployeeVO 列表应包含 idCard 字段");
        
        System.out.println("✅ 测试 2 通过：EmployeeVO 列表不包含禁止字段");
    }
    
    /**
     * 测试 3：EmployeeVO 通过 Service 转换后不包含禁止字段
     */
    @Test
    public void testConvertedEmployeeVOShouldNotContainForbiddenFields() throws Exception {
        // 获取第一个员工（如果数据库为空，跳过测试）
        List<EmployeeVO> list = employeeService.listVO();
        
        if (list == null || list.isEmpty()) {
            System.out.println("⚠️ 测试 3 跳过：数据库中没有员工记录");
            return;
        }
        
        EmployeeVO vo = list.get(0);
        
        // 将 VO 转换为 JSON 字符串
        String json = objectMapper.writeValueAsString(vo);
        
        System.out.println("Converted EmployeeVO JSON: " + json);
        
        // 断言：JSON 中不应包含禁止字段
        for (String forbiddenKey : FORBIDDEN_KEYS) {
            assertFalse(
                json.contains("\"" + forbiddenKey + "\""),
                String.format(
                    "❌ 测试失败：通过 Service 转换的 EmployeeVO 包含禁止字段 '%s'\n" +
                    "请检查 EmployeeServiceImpl.convertToVO() 是否使用了 BeanUtils.copyProperties() 全量拷贝，\n" +
                    "或 Entity 中是否存在该字段。\n" +
                    "详见文档：docs/API_FIELD_WHITELIST_RULES.md",
                    forbiddenKey
                )
            );
        }
        
        // 断言：JSON 中应包含白名单字段
        assertTrue(json.contains("\"deptId\""), "转换后的 EmployeeVO 应包含 deptId 字段");
        assertTrue(json.contains("\"idCard\""), "转换后的 EmployeeVO 应包含 idCard 字段");
        
        System.out.println("✅ 测试 3 通过：通过 Service 转换的 EmployeeVO 不包含禁止字段");
    }
    
    /**
     * 测试 4：验证白名单字段存在
     */
    @Test
    public void testEmployeeVOShouldContainWhitelistFields() throws Exception {
        // 构造一个完整的 EmployeeVO 对象
        EmployeeVO vo = new EmployeeVO();
        vo.setId(1L);
        vo.setEmployeeNo("EMP001");
        vo.setName("测试员工");
        vo.setGender(1);
        vo.setGenderName("男");
        vo.setBirthDate(LocalDate.of(1990, 1, 1));
        vo.setAge(34);
        vo.setIdCard("110101199001011234");
        vo.setPhone("13800138000");
        vo.setEmail("test@example.com");
        vo.setAddress("北京市朝阳区");
        vo.setDeptId(1L);
        vo.setPositionId(1L);
        vo.setSupervisorId(1L);
        vo.setHireDate(LocalDate.of(2020, 1, 1));
        vo.setEmploymentType(1);
        vo.setEmploymentTypeName("全职");
        vo.setStatus(1);
        vo.setStatusName("在职");
        vo.setWorkLocation("北京");
        vo.setEducation(4);
        vo.setEducationName("本科");
        vo.setMaritalStatus(1);
        vo.setMaritalStatusName("未婚");
        
        // 将 VO 转换为 JSON 字符串
        String json = objectMapper.writeValueAsString(vo);
        
        // 断言：JSON 中应包含关键白名单字段
        String[] whitelistFields = {
            "id", "employeeNo", "name",
            "gender", "genderName",
            "birthDate", "age",
            "idCard",  // ✅ 白名单字段
            "phone", "email", "address",
            "deptId",  // ✅ 白名单字段
            "positionId", "supervisorId",
            "hireDate",
            "employmentType", "employmentTypeName",
            "status", "statusName",
            "workLocation",
            "education", "educationName",
            "maritalStatus", "maritalStatusName"
        };
        
        for (String field : whitelistFields) {
            assertTrue(
                json.contains("\"" + field + "\""),
                String.format("EmployeeVO 应包含白名单字段 '%s'", field)
            );
        }
        
        System.out.println("✅ 测试 4 通过：EmployeeVO 包含所有关键白名单字段");
    }
}
