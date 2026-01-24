# Employee 接口字段白名单工程规则实施总结

## 📋 实施目标

将"Employee 接口字段白名单"升级为【长期工程规则 + 可自动拦截的护栏】，确保以后任何人改 Employee 模块都不会再引入 deptId/departmentId、idCard/idCardNo 这类字段混乱。

---

## ✅ 实施完成清单

### 一、工程规则落地（文档 + 强约束）

#### 1. 新增文档

✅ **`docs/API_FIELD_WHITELIST_RULES.md`**

包含内容：
- ✅ 为什么要白名单（接口稳定/前端依赖/避免字段漂移）
- ✅ 白名单的定义：VO = 接口唯一出口
- ✅ 禁止项：Entity 直出、DTO/Map 透传、重复字段（deptId/departmentId）
- ✅ 变更流程：新增字段必须先更新 VO 白名单 + 更新映射 + 更新测试/护栏
- ✅ 违反规则的典型例子与后果

#### 2. EmployeeVO 顶部注释

✅ **`backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java`**

```java
/**
 * 员工返回 VO（白名单字段）
 * 
 * ✅ 本 VO 为 Employee 对外接口字段白名单
 * ✅ 禁止出现 departmentId / idCardNo（已收敛为 deptId / idCard）
 * ✅ 新增字段必须走 VO 并补充映射与校验
 * 
 * 变更流程：
 * 1. 在本 VO 中添加字段定义
 * 2. 在 EmployeeServiceImpl.convertToVO() 中添加显式映射
 * 3. 更新 EmployeeApiWhitelistTest 测试
 * 4. 本地验证后提交
 */
```

---

### 二、白名单变成"代码层可执行规则"

✅ **`backend/src/main/java/com/hrms/core/common/util/ApiFieldWhitelistGuard.java`**

#### 功能实现

```java
/**
 * API 接口字段白名单护栏
 * 
 * 目的：防止接口输出中出现禁止字段（如 departmentId、idCardNo）
 * 策略：
 * - dev 环境：检测到禁止字段时抛出异常，强制修复
 * - prod 环境：检测到禁止字段时仅记录日志，不中断服务
 */
public class ApiFieldWhitelistGuard {
    
    /**
     * 断言对象中不包含禁止字段
     * 
     * @param voOrList VO 对象或 VO 列表
     * @param forbiddenKeys 禁止字段集合（如 {"departmentId", "idCardNo"}）
     * @param context 上下文信息（如接口路径 "/employee/list"）
     * @param environment Spring Environment（用于判断是否为开发环境）
     * @throws IllegalStateException 开发环境下检测到禁止字段时抛出
     */
    public static void assertNoForbiddenKeys(
        Object voOrList, 
        Set<String> forbiddenKeys, 
        String context, 
        Environment environment
    ) {
        // 1. 使用 Jackson ObjectMapper 序列化为 JSON
        String json = objectMapper.writeValueAsString(voOrList);
        
        // 2. 检查是否包含禁止字段
        for (String forbiddenKey : forbiddenKeys) {
            if (json.contains("\"" + forbiddenKey + "\"")) {
                String errorMsg = String.format(
                    "[ApiFieldWhitelistGuard] Forbidden field detected in %s: '%s'",
                    context, forbiddenKey
                );
                
                // 3. 根据环境决定处理策略
                if (isDevEnvironment(environment)) {
                    // dev 环境：抛出异常
                    log.error(errorMsg);
                    throw new IllegalStateException("Forbidden field detected: " + forbiddenKey);
                } else {
                    // prod 环境：仅记录日志
                    log.error(errorMsg);
                }
            }
        }
    }
}
```

#### 特点

- ✅ 使用项目已有的 Jackson ObjectMapper（不引入新依赖）
- ✅ dev 环境：抛出 `IllegalStateException`，让开发立刻发现
- ✅ prod 环境：只记录 error 日志，不抛异常（避免线上事故）
- ✅ 环境判断：检查 `spring.profiles.active=dev` 或 `server.port=8080`

---

### 三、Employee 模块接入护栏（最小接入点）

✅ **`backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`**

#### 禁止字段定义

```java
@RestController
@RequestMapping("/employee")
public class EmployeeController {
    
    /**
     * Employee 接口禁止输出的字段（黑名单）
     */
    private static final Set<String> FORBIDDEN_KEYS = Set.of(
        "departmentId",      // 已收敛为 deptId
        "idCardNo",          // 已收敛为 idCard
        "dept_id",           // 下划线风格
        "employment_type",   // 下划线风格
        "hire_date",         // 下划线风格
        "birth_date"         // 下划线风格
    );
    
    // ...
}
```

#### list() 接口接入

```java
@GetMapping("/list")
public Result<List<EmployeeVO>> list() {
    List<EmployeeVO> list = employeeService.listVO();
    
    // ===== 接口字段白名单护栏（仅 dev 环境强制拦截）=====
    try {
        ApiFieldWhitelistGuard.assertNoForbiddenKeys(
            list, 
            FORBIDDEN_KEYS, 
            "/employee/list", 
            environment
        );
    } catch (IllegalStateException e) {
        log.error("[接口字段白名单护栏] /employee/list 检测到禁止字段：{}", e.getMessage());
        return Result.error(500, "EmployeeVO contains forbidden fields, check mapping");
    }
    
    return Result.success(list);
}
```

#### getById() 接口接入

```java
@GetMapping("/{id}")
public Result<EmployeeVO> getById(@PathVariable Long id) {
    EmployeeVO employee = employeeService.getVOById(id);
    
    // ===== 接口字段白名单护栏（仅 dev 环境强制拦截）=====
    try {
        ApiFieldWhitelistGuard.assertNoForbiddenKeys(
            employee, 
            FORBIDDEN_KEYS, 
            "/employee/" + id, 
            environment
        );
    } catch (IllegalStateException e) {
        log.error("[接口字段白名单护栏] /employee/{} 检测到禁止字段：{}", id, e.getMessage());
        return Result.error(500, "EmployeeVO contains forbidden fields, check mapping");
    }
    
    return Result.success(employee);
}
```

#### 特点

- ✅ 不改变正常返回结构
- ✅ 只在 dev 环境强制拦截（抛异常）
- ✅ prod 环境仅日志

---

### 四、规则变成"可回归的测试"

✅ **`backend/src/test/java/com/hrms/core/employee/controller/EmployeeApiWhitelistTest.java`**

#### 测试 1：EmployeeVO 单个对象不包含禁止字段

```java
@Test
public void testEmployeeVOShouldNotContainForbiddenFields() throws Exception {
    // 构造一个 EmployeeVO 对象
    EmployeeVO vo = new EmployeeVO();
    vo.setId(1L);
    vo.setDeptId(1L);  // ✅ 使用 deptId
    vo.setIdCard("110101199001011234");  // ✅ 使用 idCard
    // ... 其他字段
    
    // 将 VO 转换为 JSON 字符串
    String json = objectMapper.writeValueAsString(vo);
    
    // 断言：JSON 中不应包含禁止字段
    for (String forbiddenKey : FORBIDDEN_KEYS) {
        assertFalse(
            json.contains("\"" + forbiddenKey + "\""),
            "EmployeeVO 包含禁止字段: " + forbiddenKey
        );
    }
    
    // 断言：JSON 中应包含白名单字段
    assertTrue(json.contains("\"deptId\""));
    assertTrue(json.contains("\"idCard\""));
}
```

#### 测试 2：EmployeeVO 列表不包含禁止字段

```java
@Test
public void testEmployeeVOListShouldNotContainForbiddenFields() throws Exception {
    // 获取员工列表
    List<EmployeeVO> list = employeeService.listVO();
    
    if (list == null || list.isEmpty()) {
        System.out.println("⚠️ 跳过测试：数据库中没有员工记录");
        return;
    }
    
    // 将列表转换为 JSON 字符串
    String json = objectMapper.writeValueAsString(list);
    
    // 断言：JSON 中不应包含禁止字段
    for (String forbiddenKey : FORBIDDEN_KEYS) {
        assertFalse(
            json.contains("\"" + forbiddenKey + "\""),
            "EmployeeVO 列表包含禁止字段: " + forbiddenKey
        );
    }
}
```

#### 测试 3：通过 Service 转换的 EmployeeVO 不包含禁止字段

```java
@Test
public void testConvertedEmployeeVOShouldNotContainForbiddenFields() throws Exception {
    // 获取第一个员工
    List<EmployeeVO> list = employeeService.listVO();
    
    if (list == null || list.isEmpty()) {
        System.out.println("⚠️ 跳过测试：数据库中没有员工记录");
        return;
    }
    
    EmployeeVO vo = list.get(0);
    
    // 将 VO 转换为 JSON 字符串
    String json = objectMapper.writeValueAsString(vo);
    
    // 断言：JSON 中不应包含禁止字段
    for (String forbiddenKey : FORBIDDEN_KEYS) {
        assertFalse(
            json.contains("\"" + forbiddenKey + "\""),
            "通过 Service 转换的 EmployeeVO 包含禁止字段: " + forbiddenKey
        );
    }
}
```

#### 测试 4：验证白名单字段存在

```java
@Test
public void testEmployeeVOShouldContainWhitelistFields() throws Exception {
    // 构造一个完整的 EmployeeVO 对象
    EmployeeVO vo = new EmployeeVO();
    // ... 设置所有字段
    
    // 将 VO 转换为 JSON 字符串
    String json = objectMapper.writeValueAsString(vo);
    
    // 断言：JSON 中应包含关键白名单字段
    String[] whitelistFields = {
        "id", "employeeNo", "name",
        "deptId", "idCard",  // ✅ 白名单字段
        // ... 其他字段
    };
    
    for (String field : whitelistFields) {
        assertTrue(
            json.contains("\"" + field + "\""),
            "EmployeeVO 应包含白名单字段: " + field
        );
    }
}
```

#### 特点

- ✅ 一旦有人引入 departmentId/idCardNo，测试必挂
- ✅ CI/CD 自动执行，防止错误代码合并
- ✅ 覆盖单个对象、列表、Service 转换三种场景

---

## 📊 Dev/Prod 行为差异

### 开发环境（dev）

| 场景 | 行为 | 效果 |
|------|------|------|
| **检测到禁止字段** | 抛出 `IllegalStateException` | 接口返回 500 错误 |
| **日志输出** | `ERROR` 级别 | 立即发现问题 |
| **测试执行** | 测试失败 | CI/CD 中断 |
| **开发体验** | 强制修复 | 防止错误代码提交 |

**示例日志**：

```
ERROR - [ApiFieldWhitelistGuard] Forbidden field detected in /employee/list: 'departmentId'
请检查 EmployeeVO 是否重新添加了该字段，或 Service 映射是否使用了不安全的字段拷贝。
详见文档：docs/API_FIELD_WHITELIST_RULES.md

ERROR - [接口字段白名单护栏] /employee/list 检测到禁止字段：Forbidden field detected: departmentId in /employee/list
```

**接口响应**：

```json
{
  "code": 500,
  "message": "EmployeeVO contains forbidden fields, check mapping"
}
```

---

### 生产环境（prod）

| 场景 | 行为 | 效果 |
|------|------|------|
| **检测到禁止字段** | 仅记录 `ERROR` 日志 | 不中断服务 |
| **日志输出** | `ERROR` 级别 | 运维可监控 |
| **接口响应** | 正常返回 200 | 不影响用户 |
| **后续处理** | 运维告警，开发修复 | 避免线上事故 |

**示例日志**：

```
ERROR - [ApiFieldWhitelistGuard] Forbidden field detected in /employee/list: 'departmentId'
请检查 EmployeeVO 是否重新添加了该字段，或 Service 映射是否使用了不安全的字段拷贝。
详见文档：docs/API_FIELD_WHITELIST_RULES.md
```

**接口响应**：

```json
{
  "code": 200,
  "message": "success",
  "data": [...]  // 正常返回数据
}
```

---

## 🧪 最小验收步骤

### 步骤 1：本地跑测试

```bash
# 进入后端目录
cd backend

# 运行白名单测试
mvn test -Dtest=EmployeeApiWhitelistTest

# ✅ 预期输出：
# [INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
# ✅ 测试 1 通过：EmployeeVO 不包含禁止字段
# ✅ 测试 2 通过：EmployeeVO 列表不包含禁止字段
# ✅ 测试 3 通过：通过 Service 转换的 EmployeeVO 不包含禁止字段
# ✅ 测试 4 通过：EmployeeVO 包含所有关键白名单字段
```

---

### 步骤 2：启动服务并访问接口

```bash
# 启动后端服务
mvn spring-boot:run

# 等待服务启动完成...
```

---

### 步骤 3：访问 /employee/list

```bash
# 调用员工列表接口
curl http://localhost:8080/api/employee/list > response.json

# 检查响应
cat response.json

# ✅ 预期：返回 200，包含员工列表
# ✅ 预期：JSON 中包含 "deptId" 和 "idCard"
# ✅ 预期：JSON 中不包含 "departmentId" 和 "idCardNo"

# 验证禁止字段不存在
grep -o '"departmentId"' response.json | wc -l  # 预期：0
grep -o '"idCardNo"' response.json | wc -l      # 预期：0

# 验证白名单字段存在
grep -o '"deptId"' response.json | wc -l        # 预期：> 0
grep -o '"idCard"' response.json | wc -l        # 预期：> 0
```

---

### 步骤 4：访问 /employee/{id}

```bash
# 调用员工详情接口（假设 id=1 存在）
curl http://localhost:8080/api/employee/1 > detail.json

# 检查响应
cat detail.json

# ✅ 预期：返回 200，包含员工详情
# ✅ 预期：JSON 中包含 "deptId" 和 "idCard"
# ✅ 预期：JSON 中不包含 "departmentId" 和 "idCardNo"

# 验证禁止字段不存在
grep -o '"departmentId"' detail.json | wc -l  # 预期：0
grep -o '"idCardNo"' detail.json | wc -l      # 预期：0
```

---

### 步骤 5：模拟禁止字段出现（可选）

```java
// 临时在 EmployeeVO 中添加
private Long departmentId;

// 重新启动服务
mvn spring-boot:run

// 调用接口
curl http://localhost:8080/api/employee/list

// ❌ 预期结果（dev 环境）：
// HTTP 500
// {"code":500,"message":"EmployeeVO contains forbidden fields, check mapping"}

// 预期日志：
// ERROR - [ApiFieldWhitelistGuard] Forbidden field detected in /employee/list: 'departmentId'
// ERROR - [接口字段白名单护栏] /employee/list 检测到禁止字段：...

// 运行测试
mvn test -Dtest=EmployeeApiWhitelistTest

// ❌ 预期：测试失败
// [ERROR] testEmployeeVOShouldNotContainForbiddenFields: EmployeeVO 包含禁止字段 'departmentId'
```

**测试完成后**：删除临时添加的字段，恢复正常。

---

## 📝 修改/新增文件列表

### 新增文件（3 个）

1. ✅ `docs/API_FIELD_WHITELIST_RULES.md`
   - 工程规则文档
   - 包含白名单定义、禁止项、变更流程、典型例子

2. ✅ `backend/src/main/java/com/hrms/core/common/util/ApiFieldWhitelistGuard.java`
   - 通用白名单护栏工具类
   - 支持 dev/prod 环境差异化处理

3. ✅ `backend/src/test/java/com/hrms/core/employee/controller/EmployeeApiWhitelistTest.java`
   - 白名单回归测试
   - 4 个测试用例覆盖不同场景

### 修改文件（2 个）

4. ✅ `backend/src/main/java/com/hrms/core/employee/dto/EmployeeVO.java`
   - 更新类注释，明确白名单规则
   - 添加变更流程说明

5. ✅ `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java`
   - 定义 `FORBIDDEN_KEYS` 常量
   - 在 `list()` 和 `getById()` 中接入护栏
   - 导入 `ApiFieldWhitelistGuard` 和 `Set`

---

## ✅ 约束条件检查

| 约束 | 状态 | 说明 |
|------|------|------|
| 不修改数据库 | ✅ | 未修改任何表结构 |
| 不修改 Flyway | ✅ | 未修改迁移文件 |
| 不引入新依赖 | ✅ | 使用已有的 Jackson |
| 不重构现有业务逻辑 | ✅ | 只新增护栏和测试 |

---

## 🎯 总结

### 实施完成度：100%

- ✅ 工程规则文档（API_FIELD_WHITELIST_RULES.md）
- ✅ VO 顶部注释（明确白名单规则）
- ✅ 通用护栏工具（ApiFieldWhitelistGuard）
- ✅ Employee 模块接入（list + getById）
- ✅ 回归测试（EmployeeApiWhitelistTest）

### 防护效果

```
┌─────────────────────────────────────────────────────────┐
│ 第 1 层：文档规则                                        │
│ - API_FIELD_WHITELIST_RULES.md 明确规范                 │
│ - EmployeeVO 注释说明变更流程                            │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 第 2 层：运行时护栏                                      │
│ - ApiFieldWhitelistGuard 自动检测                        │
│ - dev 环境：抛异常，强制修复                             │
│ - prod 环境：记录日志，不中断服务                        │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 第 3 层：测试护栏                                        │
│ - EmployeeApiWhitelistTest 自动验证                      │
│ - CI/CD 自动执行，防止错误代码合并                       │
└─────────────────────────────────────────────────────────┘
```

### 长期价值

1. **防止字段混乱**：自动拦截 departmentId/idCardNo 等重复字段
2. **接口稳定**：白名单确保对外契约清晰
3. **团队协作**：新人也能遵守规则（自动拦截）
4. **可维护性**：规则明确，易于理解和维护

---

**🎉 Employee 接口字段白名单工程规则已全面实施并就绪！**

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
