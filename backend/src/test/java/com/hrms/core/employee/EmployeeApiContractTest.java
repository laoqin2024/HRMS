package com.hrms.core.employee;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrms.core.employee.contract.EmployeeFieldContract;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Employee API 契约测试（字段白名单护栏 + SSOT 绑定）
 * 
 * 设计原则：
 * - 所有字段规则从 EmployeeFieldContract（SSOT）读取
 * - 禁止硬编码字段名
 * - 规则变化时，测试自动跟着变化
 * 
 * 核心验证：
 * 1. 输出字段白名单：/api/employee/list 和 /api/employee/{id} 返回的字段必须符合 readableResponseKeys
 * 2. 禁止字段检测：响应绝不包含 forbiddenKeys（尤其 departmentId、idCardNo）
 * 3. 枚举字段类型：枚举字段（gender、employmentType、status）必须是数字类型
 * 4. 入参字段白名单：POST /employee 只允许提交 writableKeys
 * 5. 禁止字段拒绝：POST /employee 提交 departmentId / idCardNo / createTime / genderName 等返回 code=400
 * 6. 只读字段拒绝：POST /employee 提交只读字段时必须返回 code=400
 * 
 * @author HRMS Team
 * @since V3.1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")  // 使用 test profile，加载 application-test.yml（关闭鉴权）
public class EmployeeApiContractTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    /**
     * 必须为数字类型的枚举字段
     */
    private static final Set<String> NUMBER_ENUM_FIELDS = Set.of(
        "gender",
        "employmentType",
        "status",
        "education",
        "maritalStatus"
    );
    
    private Long createdEmployeeId;
    
    @BeforeEach
    void setUp() throws Exception {
        // 确保至少有一条员工数据用于测试
        ensureEmployeeDataExists();
    }
    
    /**
     * 确保数据库中至少有一条员工数据
     * 如果 list 为空，则自动创建一条测试员工
     */
    private void ensureEmployeeDataExists() throws Exception {
        // 调用 list 接口检查是否有数据
        MvcResult listResult = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String listResponse = listResult.getResponse().getContentAsString();
        JsonNode listRoot = objectMapper.readTree(listResponse);
        JsonNode dataArray = listRoot.get("data");
        
        // 如果数据为空，创建一条测试员工
        if (dataArray == null || dataArray.size() == 0) {
            System.out.println("⚠️ 数据库中没有员工记录，自动创建测试员工...");
            createdEmployeeId = createTestEmployee();
            System.out.println("✅ 测试员工创建成功，ID: " + createdEmployeeId);
        } else {
            System.out.println("✅ 数据库中已有 " + dataArray.size() + " 条员工记录");
        }
    }
    
    /**
     * 创建一条测试员工
     * 
     * @return 创建的员工 ID
     */
    private Long createTestEmployee() throws Exception {
        // 构造员工保存请求
        Map<String, Object> request = new HashMap<>();
        request.put("employeeNo", "TEST" + System.currentTimeMillis());
        request.put("name", "测试员工-契约测试");
        request.put("gender", 1);  // 男
        request.put("deptId", 1L);
        request.put("positionId", 1L);
        request.put("hireDate", "2024-01-01");
        request.put("employmentType", 1);  // 全职
        request.put("status", 1);  // 在职
        
        String requestBody = objectMapper.writeValueAsString(request);
        
        // 调用保存接口
        MvcResult result = mockMvc.perform(post("/employee")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();
        
        String response = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        
        // 验证保存成功
        assertEquals(200, root.get("code").asInt(), "创建测试员工失败");
        
        // 获取创建的员工 ID（通过 list 接口获取最新的员工）
        MvcResult listResult = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String listResponse = listResult.getResponse().getContentAsString();
        JsonNode listRoot = objectMapper.readTree(listResponse);
        JsonNode dataArray = listRoot.get("data");
        
        if (dataArray != null && dataArray.size() > 0) {
            return dataArray.get(dataArray.size() - 1).get("id").asLong();
        }
        
        return null;
    }
    
    /**
     * 测试 1：/api/employee/list 返回的字段必须符合白名单
     */
    @Test
    public void testEmployeeListShouldMatchWhitelist() throws Exception {
        // 调用员工列表接口
        MvcResult result = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String response = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        
        // 验证返回结构
        assertEquals(200, root.get("code").asInt(), "接口返回 code 应为 200");
        assertTrue(root.has("data"), "接口返回应包含 data 字段");
        
        JsonNode dataArray = root.get("data");
        assertTrue(dataArray.isArray(), "data 应为数组");
        assertTrue(dataArray.size() > 0, "data 数组不应为空（已通过 setUp 确保有数据）");
        
        // 获取第一个员工对象
        JsonNode employee = dataArray.get(0);
        
        // 验证字段白名单
        validateFieldWhitelist(employee, "/employee/list");
        
        System.out.println("✅ 测试 1 通过：/api/employee/list 返回的字段符合白名单");
    }
    
    /**
     * 测试 2：/api/employee/{id} 返回的字段必须符合白名单
     */
    @Test
    public void testEmployeeDetailShouldMatchWhitelist() throws Exception {
        // 先获取一个员工 ID
        MvcResult listResult = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String listResponse = listResult.getResponse().getContentAsString();
        JsonNode listRoot = objectMapper.readTree(listResponse);
        JsonNode dataArray = listRoot.get("data");
        
        assertTrue(dataArray.size() > 0, "数据库中应有员工记录");
        
        Long employeeId = dataArray.get(0).get("id").asLong();
        
        // 调用员工详情接口
        MvcResult result = mockMvc.perform(get("/employee/" + employeeId))
                .andExpect(status().isOk())
                .andReturn();
        
        String response = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        
        // 验证返回结构
        assertEquals(200, root.get("code").asInt(), "接口返回 code 应为 200");
        assertTrue(root.has("data"), "接口返回应包含 data 字段");
        
        JsonNode employee = root.get("data");
        assertNotNull(employee, "data 不应为 null");
        
        // 验证字段白名单
        validateFieldWhitelist(employee, "/employee/" + employeeId);
        
        System.out.println("✅ 测试 2 通过：/api/employee/{id} 返回的字段符合白名单");
    }
    
    /**
     * 测试 3：禁止字段不能出现在接口返回中（从 SSOT 读取规则）
     * 
     * 重点验证：departmentId、idCardNo 等禁止字段不得出现
     */
    @Test
    public void testForbiddenFieldsShouldNotExist() throws Exception {
        // 调用员工列表接口
        MvcResult result = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String response = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        JsonNode dataArray = root.get("data");
        
        assertTrue(dataArray.size() > 0, "数据库中应有员工记录");
        
        JsonNode employee = dataArray.get(0);
        
        // 从 EmployeeFieldContract 读取禁止字段（SSOT）
        Set<String> forbiddenKeys = EmployeeFieldContract.forbiddenKeys();
        
        // 验证禁止字段不存在
        for (String forbiddenKey : forbiddenKeys) {
            assertFalse(
                employee.has(forbiddenKey),
                String.format(
                    "❌ 测试失败：接口返回包含禁止字段 '%s'\n" +
                    "请检查 EmployeeVO 是否重新添加了该字段。\n" +
                    "详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                    forbiddenKey
                )
            );
        }
        
        // 特别验证：departmentId 和 idCardNo 必须不存在
        assertFalse(employee.has("departmentId"), 
            "❌ 严重错误：响应包含 departmentId，已收敛为 deptId，禁止使用！");
        assertFalse(employee.has("idCardNo"), 
            "❌ 严重错误：响应包含 idCardNo，已收敛为 idCard，禁止使用！");
        
        // 验证：deptId 必须存在（唯一允许的部门字段）
        assertTrue(employee.has("deptId"), 
            "❌ 错误：响应缺少 deptId，这是唯一允许的部门字段！");
        
        System.out.println("✅ 测试 3 通过：禁止字段不存在（共检查 " + forbiddenKeys.size() + " 个禁止字段）");
        System.out.println("✅ 特别验证：departmentId 不存在，deptId 存在（字段收敛成功）");
    }
    
    /**
     * 测试 4：枚举字段必须是数字类型
     */
    @Test
    public void testEnumFieldsShouldBeNumber() throws Exception {
        // 调用员工列表接口
        MvcResult result = mockMvc.perform(get("/employee/list"))
                .andExpect(status().isOk())
                .andReturn();
        
        String response = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        JsonNode dataArray = root.get("data");
        
        assertTrue(dataArray.size() > 0, "数据库中应有员工记录");
        
        JsonNode employee = dataArray.get(0);
        
        // 验证枚举字段类型
        for (String enumField : NUMBER_ENUM_FIELDS) {
            if (employee.has(enumField) && !employee.get(enumField).isNull()) {
                assertTrue(
                    employee.get(enumField).isNumber(),
                    String.format(
                        "❌ 测试失败：枚举字段 '%s' 应为数字类型，实际为 %s\n" +
                        "当前值：%s",
                        enumField,
                        employee.get(enumField).getNodeType(),
                        employee.get(enumField)
                    )
                );
            }
        }
        
        System.out.println("✅ 测试 4 通过：枚举字段（gender、employmentType、status 等）为数字类型");
    }
    
    /**
     * 测试 5：保存接口应拒绝禁止字段（从 SSOT 读取规则）
     * 
     * 重点验证：departmentId、idCardNo、createTime 等禁止字段必须返回 400
     */
    @Test
    public void testSaveShouldRejectForbiddenFields() throws Exception {
        // 从 EmployeeFieldContract 读取禁止字段（SSOT）
        Set<String> forbiddenKeys = EmployeeFieldContract.forbiddenKeys();
        
        // 选择几个典型的禁止字段进行测试（重点：departmentId、idCardNo）
        String[] testForbiddenKeys = {"departmentId", "idCardNo", "createTime", "genderName"};
        
        for (String forbiddenKey : testForbiddenKeys) {
            if (!forbiddenKeys.contains(forbiddenKey)) {
                continue; // 跳过不在禁止列表中的字段
            }
            
            // 构造包含禁止字段的请求
            Map<String, Object> request = new HashMap<>();
            request.put("employeeNo", "TEST_FORBIDDEN_" + System.currentTimeMillis());
            request.put("name", "测试禁止字段");
            request.put("deptId", 1);
            request.put(forbiddenKey, "illegal_value"); // 添加禁止字段
            
            String requestBody = objectMapper.writeValueAsString(request);
            
            // 调用保存接口
            MvcResult result = mockMvc.perform(post("/employee")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isOk())
                    .andReturn();
            
            String response = result.getResponse().getContentAsString();
            JsonNode root = objectMapper.readTree(response);
            
            // 断言：返回 400 错误
            assertEquals(400, root.get("code").asInt(), 
                String.format("提交禁止字段 '%s' 应返回 400", forbiddenKey));
            
            // 断言：错误消息包含禁止字段名
            String message = root.get("message").asText();
            assertTrue(message.contains(forbiddenKey), 
                String.format("错误消息应包含禁止字段名 '%s'，实际消息：%s", forbiddenKey, message));
            
            System.out.println(String.format("✅ 禁止字段 '%s' 被正确拒绝", forbiddenKey));
        }
        
        System.out.println("✅ 测试 5 通过：保存接口正确拒绝禁止字段（重点验证：departmentId、idCardNo）");
    }
    
    /**
     * 测试 6：保存接口应拒绝只读字段（从 SSOT 读取规则）
     */
    @Test
    public void testSaveShouldRejectReadOnlyFields() throws Exception {
        // 从 EmployeeFieldContract 读取只读字段（SSOT）
        Set<String> readOnlyKeys = EmployeeFieldContract.readOnlyKeys();
        
        // 选择几个典型的只读字段进行测试
        String[] testReadOnlyKeys = {"age", "genderName", "createTime"};
        
        for (String readOnlyKey : testReadOnlyKeys) {
            if (!readOnlyKeys.contains(readOnlyKey)) {
                continue; // 跳过不在只读列表中的字段
            }
            
            // 构造包含只读字段的请求
            Map<String, Object> request = new HashMap<>();
            request.put("employeeNo", "TEST_READONLY_" + System.currentTimeMillis());
            request.put("name", "测试只读字段");
            request.put("deptId", 1);
            request.put(readOnlyKey, "illegal_value"); // 添加只读字段
            
            String requestBody = objectMapper.writeValueAsString(request);
            
            // 调用保存接口
            MvcResult result = mockMvc.perform(post("/employee")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isOk())
                    .andReturn();
            
            String response = result.getResponse().getContentAsString();
            JsonNode root = objectMapper.readTree(response);
            
            // 断言：返回 400 错误
            assertEquals(400, root.get("code").asInt(), 
                String.format("提交只读字段 '%s' 应返回 400", readOnlyKey));
            
            // 断言：错误消息包含只读字段名
            String message = root.get("message").asText();
            assertTrue(message.contains(readOnlyKey), 
                String.format("错误消息应包含只读字段名 '%s'，实际消息：%s", readOnlyKey, message));
            
            System.out.println(String.format("✅ 只读字段 '%s' 被正确拒绝", readOnlyKey));
        }
        
        System.out.println("✅ 测试 6 通过：保存接口正确拒绝只读字段");
    }
    
    /**
     * 测试 7：保存接口应允许白名单字段（从 SSOT 读取规则）
     */
    @Test
    public void testSaveShouldAllowWhitelistFields() throws Exception {
        // 构造只包含白名单字段的请求
        Map<String, Object> request = new HashMap<>();
        request.put("employeeNo", "TEST_WHITELIST_" + System.currentTimeMillis());
        request.put("name", "测试白名单字段");
        request.put("gender", 1);
        request.put("deptId", 1);
        request.put("positionId", 1);
        request.put("hireDate", "2026-01-01");
        request.put("employmentType", 1);
        request.put("status", 1);
        
        String requestBody = objectMapper.writeValueAsString(request);
        
        // 调用保存接口
        MvcResult result = mockMvc.perform(post("/employee")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();
        
        String response = result.getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        
        // 断言：返回 200 成功
        assertEquals(200, root.get("code").asInt(), 
            "提交白名单字段应返回 200，实际响应：" + response);
        
        System.out.println("✅ 测试 7 通过：保存接口正确接受白名单字段");
    }
    
    /**
     * 验证字段白名单（从 SSOT 读取规则）
     * 
     * @param employee 员工 JSON 对象
     * @param context 上下文信息（接口路径）
     */
    private void validateFieldWhitelist(JsonNode employee, String context) {
        // 获取实际返回的字段
        Set<String> actualFields = new HashSet<>();
        employee.fieldNames().forEachRemaining(actualFields::add);
        
        // 从 EmployeeFieldContract 读取可读字段白名单（SSOT）
        Set<String> whitelistKeys = EmployeeFieldContract.readableResponseKeys();
        
        // 1. 检查是否有多余字段（不在白名单中）
        Set<String> extraFields = new HashSet<>(actualFields);
        extraFields.removeAll(whitelistKeys);
        
        assertTrue(
            extraFields.isEmpty(),
            String.format(
                "❌ 测试失败：%s 返回了白名单之外的字段：%s\n" +
                "请检查 EmployeeVO 是否新增了未经审核的字段。\n" +
                "详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                context,
                extraFields
            )
        );
        
        // 2. 检查是否缺少白名单字段
        Set<String> missingFields = new HashSet<>(whitelistKeys);
        missingFields.removeAll(actualFields);
        
        assertTrue(
            missingFields.isEmpty(),
            String.format(
                "❌ 测试失败：%s 缺少白名单字段：%s\n" +
                "请检查 EmployeeVO 或 Service 映射逻辑是否遗漏了字段。\n" +
                "详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md",
                context,
                missingFields
            )
        );
        
        // 3. 验证字段数量
        assertEquals(
            whitelistKeys.size(),
            actualFields.size(),
            String.format(
                "❌ 测试失败：%s 返回的字段数量不符合预期\n" +
                "预期：%d 个字段\n" +
                "实际：%d 个字段\n" +
                "多余字段：%s\n" +
                "缺少字段：%s",
                context,
                whitelistKeys.size(),
                actualFields.size(),
                extraFields,
                missingFields
            )
        );
        
        System.out.println(String.format(
            "✅ 字段白名单验证通过：%s 返回 %d 个字段，全部符合白名单（从 SSOT 读取）",
            context,
            actualFields.size()
        ));
    }
}
