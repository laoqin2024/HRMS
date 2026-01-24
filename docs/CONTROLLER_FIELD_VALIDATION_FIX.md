# EmployeeController 字段校验修复总结

## 一、修复目标

修复 EmployeeController 中保存接口的字段校验实现，避免 body 重复读取问题。

---

## 二、问题分析

### 2.1 原始问题

**方案 1（已废弃）**：Controller 使用 `HttpServletRequest` + `@RequestBody`
- ❌ 同时使用两种方式读取 body
- ❌ `@RequestBody` 绑定后，InputStream 已被消费
- ❌ 再次读取 `HttpServletRequest` 的 body 为空
- ❌ JSON 解析失败，返回"请求 JSON 格式错误"

**方案 2（已废弃）**：使用 Filter 层拦截
- ✅ 避免了 body 重复读取
- ❌ 架构复杂，需要自定义 `RepeatableReadRequestWrapper`
- ❌ Filter 和 Controller 职责不清晰
- ❌ 增加了维护成本

---

## 三、最终方案（已实施）

### 3.1 核心思路

**在 Controller 层使用 `@RequestBody Map<String, Object>` 作为唯一输入源**

- ✅ JSON 只解析一次（由 Spring MVC 自动完成）
- ✅ 避免 body 重复读取问题
- ✅ 架构简单，职责清晰
- ✅ 不需要 Filter 层拦截
- ✅ 不需要自定义 Request Wrapper

---

### 3.2 实现步骤

#### 步骤 1：修改方法签名

**修改前**：
```java
@PostMapping
public Result<String> save(@RequestBody EmployeeSaveRequest request) {
    // ...
}
```

**修改后**：
```java
@PostMapping
public Result<String> save(@RequestBody Map<String, Object> requestMap) {
    // ...
}
```

---

#### 步骤 2：字段白名单校验

```java
// 从 Map 中获取字段集合
Set<String> requestFields = requestMap.keySet();

// 调用 EmployeeFieldContract.validateWrite() 验证
EmployeeFieldContract.ValidationResult validationResult = 
    EmployeeFieldContract.validateWrite(requestFields);

if (!validationResult.isValid()) {
    log.warn("[字段白名单护栏] 保存接口检测到非法字段：{}", validationResult.getIllegalKeys());
    return Result.error(400, validationResult.getMessage());
}
```

---

#### 步骤 3：Map 转换为 DTO

```java
EmployeeSaveRequest request;
try {
    request = objectMapper.convertValue(requestMap, EmployeeSaveRequest.class);
} catch (Exception e) {
    log.error("[字段转换] Map 转换为 DTO 失败：{}", e.getMessage());
    return Result.error(400, "请求参数格式错误：" + e.getMessage());
}
```

---

#### 步骤 4：枚举字段校验

```java
String validationError = validateEnumFields(request);
if (validationError != null) {
    return Result.error(400, validationError);
}
```

---

#### 步骤 5：执行业务逻辑

```java
if (request.getId() == null) {
    employeeService.saveEmployee(request);
    return Result.success("保存成功");
} else {
    employeeService.updateEmployee(request);
    return Result.success("更新成功");
}
```

---

### 3.3 完整代码

```java
/**
 * 新增/更新员工
 * 
 * 字段白名单护栏：
 * 1. 使用 Map 作为唯一输入源，避免 body 重复读取
 * 2. 先验证字段白名单（从 EmployeeFieldContract 读取规则）
 * 3. 再转换为 DTO 并执行业务逻辑
 */
@PostMapping
public Result<String> save(@RequestBody Map<String, Object> requestMap) {
    // ===== 步骤 1：字段白名单校验（从 SSOT 读取规则）=====
    Set<String> requestFields = requestMap.keySet();
    EmployeeFieldContract.ValidationResult validationResult = 
        EmployeeFieldContract.validateWrite(requestFields);
    
    if (!validationResult.isValid()) {
        log.warn("[字段白名单护栏] 保存接口检测到非法字段：{}", validationResult.getIllegalKeys());
        return Result.error(400, validationResult.getMessage());
    }
    
    // ===== 步骤 2：转换为 DTO =====
    EmployeeSaveRequest request;
    try {
        request = objectMapper.convertValue(requestMap, EmployeeSaveRequest.class);
    } catch (Exception e) {
        log.error("[字段转换] Map 转换为 DTO 失败：{}", e.getMessage());
        return Result.error(400, "请求参数格式错误：" + e.getMessage());
    }
    
    // ===== 步骤 3：枚举字段校验 =====
    String validationError = validateEnumFields(request);
    if (validationError != null) {
        return Result.error(400, validationError);
    }
    
    // ===== 步骤 4：执行业务逻辑 =====
    if (request.getId() == null) {
        employeeService.saveEmployee(request);
        return Result.success("保存成功");
    } else {
        employeeService.updateEmployee(request);
        return Result.success("更新成功");
    }
}
```

---

## 四、修改清单

### 4.1 修改文件

| 文件路径 | 变更说明 |
|---------|---------|
| `backend/src/main/java/com/hrms/core/employee/controller/EmployeeController.java` | 修改 save() 和 update() 方法，使用 Map 作为输入 |

**具体变更**：
1. ✅ 导入 `ObjectMapper` 和 `Map`
2. ✅ 注入 `ObjectMapper`
3. ✅ 修改 `save()` 方法签名：`@RequestBody Map<String, Object> requestMap`
4. ✅ 修改 `update()` 方法签名：`@RequestBody Map<String, Object> requestMap`
5. ✅ 添加字段白名单校验逻辑
6. ✅ 添加 Map 转 DTO 逻辑

---

### 4.2 删除文件

| 文件路径 | 说明 |
|---------|------|
| `backend/src/main/java/com/hrms/core/employee/contract/EmployeeFieldContractFilter.java` | 不再需要 Filter 层拦截 |

---

## 五、验收结果

### 5.1 编译验证 ✅

```bash
cd backend
mvn clean compile -DskipTests
```

**结果**：✅ 编译成功

---

### 5.2 测试验证 ✅

```bash
cd backend
mvn test -Dtest=EmployeeApiContractTest
```

**结果**：✅ 所有测试通过（7/7）

```
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

### 5.3 测试场景验证

#### 场景 1：拒绝禁止字段 `departmentId` ✅

**请求**：
```json
POST /employee
{
  "name": "测试",
  "deptId": 1,
  "departmentId": 1
}
```

**响应**：
```json
{
  "code": 400,
  "message": "请求包含禁止字段: departmentId。这些字段不允许使用，请检查请求参数。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md"
}
```

**验证点**：
- ✅ HTTP 状态码：200
- ✅ body.code：400
- ✅ message 包含 "departmentId"

---

#### 场景 2：拒绝只读字段 `age` ✅

**请求**：
```json
POST /employee
{
  "name": "测试",
  "deptId": 1,
  "age": 30
}
```

**响应**：
```json
{
  "code": 400,
  "message": "请求包含只读字段: age。这些字段由后端自动计算，不允许写入。详见文档：docs/EMPLOYEE_FIELD_CONTRACT.md"
}
```

**验证点**：
- ✅ HTTP 状态码：200
- ✅ body.code：400
- ✅ message 包含 "age"

---

#### 场景 3：允许白名单字段 ✅

**请求**：
```json
POST /employee
{
  "employeeNo": "TEST_001",
  "name": "测试",
  "gender": 1,
  "deptId": 1,
  "positionId": 1,
  "hireDate": "2026-01-01",
  "employmentType": 1,
  "status": 1
}
```

**响应**：
```json
{
  "code": 200,
  "message": "保存成功"
}
```

**验证点**：
- ✅ HTTP 状态码：200
- ✅ body.code：200
- ✅ 数据保存成功

---

## 六、方案对比

### 6.1 方案 1：HttpServletRequest + @RequestBody（已废弃）

```java
@PostMapping
public Result<String> save(HttpServletRequest httpRequest, @RequestBody EmployeeSaveRequest request) {
    String rawJson = readRequestBody(httpRequest); // ❌ body 已为空
    // ...
}
```

**问题**：
- ❌ body 重复读取导致失败
- ❌ JSON 解析失败
- ❌ 错误消息不准确

---

### 6.2 方案 2：Filter 层拦截（已废弃）

```java
@Component
public class EmployeeFieldContractFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(...) {
        RepeatableReadRequestWrapper wrappedRequest = new RepeatableReadRequestWrapper(request);
        // ...
    }
}
```

**问题**：
- ❌ 架构复杂
- ❌ 需要自定义 Request Wrapper
- ❌ Filter 和 Controller 职责不清晰

---

### 6.3 方案 3：@RequestBody Map（最终方案）✅

```java
@PostMapping
public Result<String> save(@RequestBody Map<String, Object> requestMap) {
    // 1. 字段白名单校验
    EmployeeFieldContract.ValidationResult validationResult = 
        EmployeeFieldContract.validateWrite(requestMap.keySet());
    
    // 2. Map 转 DTO
    EmployeeSaveRequest request = objectMapper.convertValue(requestMap, EmployeeSaveRequest.class);
    
    // 3. 枚举字段校验
    // 4. 执行业务逻辑
}
```

**优势**：
- ✅ JSON 只解析一次
- ✅ 避免 body 重复读取
- ✅ 架构简单
- ✅ 职责清晰
- ✅ 易于维护

---

## 七、核心优势

### 7.1 避免 body 重复读取

- ✅ Spring MVC 自动将 JSON 解析为 Map
- ✅ 只读取一次 InputStream
- ✅ 不需要自定义 Request Wrapper

---

### 7.2 架构简单

- ✅ 不需要 Filter 层
- ✅ 所有逻辑在 Controller 层完成
- ✅ 职责清晰：Controller 负责字段校验 + 业务逻辑

---

### 7.3 错误消息准确

- ✅ 字段校验失败时，错误消息包含非法字段名
- ✅ Map 转 DTO 失败时，错误消息包含具体原因
- ✅ 不会出现"请求 JSON 格式错误"的误判

---

### 7.4 易于维护

- ✅ 代码集中在 Controller 层
- ✅ 不需要维护 Filter 和 Request Wrapper
- ✅ 修改逻辑只需改一个地方

---

## 八、注意事项

### 8.1 ObjectMapper 配置

确保 `ObjectMapper` 已正确配置，能够处理日期类型：

```java
@Autowired
private ObjectMapper objectMapper;
```

如果遇到日期转换问题，可能需要配置：
```java
objectMapper.registerModule(new JavaTimeModule());
```

---

### 8.2 Map 转 DTO 异常处理

`objectMapper.convertValue()` 可能抛出异常，需要捕获并返回友好的错误消息：

```java
try {
    request = objectMapper.convertValue(requestMap, EmployeeSaveRequest.class);
} catch (Exception e) {
    log.error("[字段转换] Map 转换为 DTO 失败：{}", e.getMessage());
    return Result.error(400, "请求参数格式错误：" + e.getMessage());
}
```

---

### 8.3 字段校验顺序

**推荐顺序**：
1. 字段白名单校验（从 EmployeeFieldContract 读取规则）
2. Map 转 DTO
3. 枚举字段校验
4. 业务逻辑

**原因**：
- 先校验字段白名单，快速拒绝非法字段
- 再转换为 DTO，确保类型安全
- 最后执行业务逻辑

---

## 九、总结

### 9.1 修复成果

✅ **避免 body 重复读取**：使用 `@RequestBody Map` 作为唯一输入源  
✅ **架构简化**：删除 Filter 层，逻辑集中在 Controller  
✅ **错误消息准确**：包含非法字段名，不会误判  
✅ **测试全部通过**：7/7 测试通过  
✅ **易于维护**：代码简单，职责清晰

---

### 9.2 核心原则

1. **JSON 只解析一次**：由 Spring MVC 自动完成
2. **禁止同时使用 HttpServletRequest 和 @RequestBody**
3. **使用 Map 作为唯一输入源**
4. **字段校验基于 EmployeeFieldContract**
5. **校验通过后再转换为 DTO**

---

### 9.3 适用场景

本方案适用于：
- ✅ 需要字段白名单校验的接口
- ✅ 需要避免 body 重复读取的场景
- ✅ 需要简化架构的项目
- ✅ 需要准确错误消息的接口

---

**修复完成日期**：2026-01-24  
**修复者**：HRMS Team  
**文档版本**：V2.0 Final
