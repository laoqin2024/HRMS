# API 接口字段白名单规则

## 📋 为什么需要白名单

### 核心问题

在 HRMS 项目的演进过程中，我们遇到了以下字段混乱问题：

1. **字段重复**：`deptId` 和 `departmentId` 同时出现在接口返回中
2. **命名不一致**：`idCard` 和 `idCardNo` 混用
3. **字段漂移**：Entity 内部字段（如下划线风格 `dept_id`）泄露到接口
4. **前端困惑**：前端不知道该用哪个字段，导致兼容代码膨胀

### 白名单的价值

| 维度 | 无白名单 | 有白名单 |
|------|---------|---------|
| **接口稳定性** | 字段随意增删，前端频繁适配 | 字段变更受控，接口稳定 |
| **前端依赖** | 不确定哪些字段可用 | 明确字段契约 |
| **字段漂移** | Entity 字段容易泄露 | VO 层隔离，防止泄露 |
| **维护成本** | 字段混乱，排查困难 | 字段清晰，易于维护 |
| **团队协作** | 新人容易引入重复字段 | 规则明确，自动拦截 |

---

## 🎯 白名单的定义

### 核心原则

> **VO = 接口唯一出口**

```
┌─────────────────────────────────────────────────────────┐
│ 数据库层（DB）                                           │
│ dept_id, id_card (下划线风格)                            │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 实体层（Entity）                                         │
│ deptId, idCard (驼峰风格)                                │
│ ❌ 禁止直接返回给前端                                    │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ VO 层（唯一出口）                                        │
│ ✅ EmployeeVO - 白名单字段                               │
│ ✅ 只包含对外承诺的字段                                  │
│ ✅ 字段命名统一、无重复                                  │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ API JSON 输出                                            │
│ {"deptId": 1, "idCard": "..."}                          │
│ ✅ 前端可以安全依赖                                      │
└─────────────────────────────────────────────────────────┘
```

### 白名单字段示例（Employee 模块）

**允许输出的字段**（共 47 个）：

- 基础信息：`id`, `employeeNo`, `name`, `gender`, `genderName`, `birthDate`, `age`, `idCard`, `phone`, `email`, `address`
- 户籍信息：`hukouProvince`, `hukouCity`, `hukouDistrict`, `hukouAddressDetail`, `hukouPostalCode`
- 现居信息：`residenceProvince`, `residenceCity`, `residenceDistrict`, `residenceAddressDetail`, `residencePostalCode`
- 联系人信息：`mailingAddress`, `emergencyContactName`, `emergencyContactPhone`, `emergencyContactAddress`
- 工作信息：`deptId`, `positionId`, `supervisorId`, `hireDate`, `employmentType`, `employmentTypeName`, `status`, `statusName`, `resignDate`, `workLocation`
- 学历信息：`education`, `educationName`, `maritalStatus`, `maritalStatusName`, `graduationSchool`, `graduationDate`, `major`
- 系统信息：`remark`, `createTime`, `updateTime`

---

## ❌ 禁止项

### 1. 禁止 Entity 直出

```java
// ❌ 错误示例
@GetMapping("/list")
public Result<List<Employee>> list() {
    return Result.success(employeeService.list());  // Entity 直接返回
}

// ✅ 正确示例
@GetMapping("/list")
public Result<List<EmployeeVO>> list() {
    return Result.success(employeeService.listVO());  // 通过 VO 返回
}
```

**原因**：Entity 包含数据库内部字段（如下划线风格），不应暴露给前端。

---

### 2. 禁止 DTO/Map 透传

```java
// ❌ 错误示例
@GetMapping("/list")
public Result<List<Map<String, Object>>> list() {
    return Result.success(employeeMapper.selectMaps(...));  // Map 透传
}

// ✅ 正确示例
@GetMapping("/list")
public Result<List<EmployeeVO>> list() {
    return Result.success(employeeService.listVO());  // 通过 VO 返回
}
```

**原因**：Map 无类型约束，字段容易失控。

---

### 3. 禁止重复字段

```java
// ❌ 错误示例
@Data
public class EmployeeVO {
    private Long deptId;
    private Long departmentId;  // 重复字段
}

// ✅ 正确示例
@Data
public class EmployeeVO {
    private Long deptId;  // 只保留一个
}
```

**禁止的重复字段组合**：

| 禁止组合 | 原因 | 正确字段 |
|---------|------|---------|
| `deptId` + `departmentId` | 语义重复 | 只用 `deptId` |
| `idCard` + `idCardNo` | 语义重复 | 只用 `idCard` |
| `status` + `statusCode` | 语义重复 | 只用 `status` |

**注意**：`status` + `statusName` 是允许的（code + label 模式）。

---

### 4. 禁止下划线风格字段

```java
// ❌ 错误示例
@Data
public class EmployeeVO {
    private Long dept_id;           // 下划线风格
    private Integer employment_type; // 下划线风格
}

// ✅ 正确示例
@Data
public class EmployeeVO {
    private Long deptId;            // 驼峰风格
    private Integer employmentType;  // 驼峰风格
}
```

**原因**：对外接口必须使用驼峰命名，符合 JSON 规范。

---

## 🔄 变更流程

### 新增字段的标准流程

```
1. 需求确认
   ↓
2. 更新 EmployeeVO（添加字段定义）
   ↓
3. 更新 Service 映射（convertToVO 中添加显式映射）
   ↓
4. 更新护栏白名单（如果需要）
   ↓
5. 更新测试（EmployeeApiWhitelistTest）
   ↓
6. 本地验证（运行测试 + 启动服务）
   ↓
7. 提交代码
```

### 详细步骤

#### 步骤 1：更新 EmployeeVO

```java
@Data
public class EmployeeVO {
    // ... 现有字段 ...
    
    // 新增字段
    private String newField;  // 新增字段说明
}
```

#### 步骤 2：更新 Service 映射

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    
    // ... 现有映射 ...
    
    // 新增字段映射
    vo.setNewField(employee.getNewField());
    
    return vo;
}
```

#### 步骤 3：更新护栏白名单（如果需要）

如果新增字段可能与现有字段冲突，需要更新 `forbiddenKeys`：

```java
// 例如：新增 deptName，需要禁止 departmentName
Set<String> forbiddenKeys = Set.of(
    "departmentId", "idCardNo", 
    "departmentName"  // 新增禁止项
);
```

#### 步骤 4：更新测试

```java
@Test
public void testEmployeeVOWhitelist() {
    // ... 现有测试 ...
    
    // 验证新增字段存在
    assertTrue(json.contains("\"newField\""));
}
```

#### 步骤 5：本地验证

```bash
# 运行测试
mvn test -Dtest=EmployeeApiWhitelistTest

# 启动服务
mvn spring-boot:run

# 调用接口验证
curl http://localhost:8080/api/employee/list
```

---

## ⚠️ 违反规则的典型例子与后果

### 例子 1：重新引入 departmentId

**违规代码**：

```java
@Data
public class EmployeeVO {
    private Long deptId;
    private Long departmentId;  // ❌ 重新引入
}
```

**后果**：

1. **开发环境**：
   - 护栏触发，抛出 `IllegalStateException`
   - 接口返回 500 错误
   - 日志输出：`[ApiFieldWhitelistGuard] Forbidden field detected: departmentId`

2. **测试环境**：
   - `EmployeeApiWhitelistTest` 测试失败
   - CI/CD 流水线中断

3. **生产环境**（如果绕过了前两层）：
   - 仅记录 error 日志，不中断服务
   - 前端收到两个字段，不知道用哪个
   - 数据不一致风险

---

### 例子 2：Entity 直出

**违规代码**：

```java
@GetMapping("/list")
public Result<List<Employee>> list() {
    return Result.success(employeeService.list());  // ❌ Entity 直出
}
```

**后果**：

1. **字段泄露**：
   - 数据库内部字段（如 `dept_id`）暴露给前端
   - 下划线风格字段污染接口

2. **安全风险**：
   - 可能暴露敏感字段（如密码哈希、内部标识）

3. **维护困难**：
   - 数据库字段变更直接影响前端
   - 无法做字段隔离和转换

---

### 例子 3：使用 BeanUtils 全量拷贝

**违规代码**：

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    BeanUtils.copyProperties(employee, vo);  // ❌ 全量拷贝
    return vo;
}
```

**后果**：

1. **字段失控**：
   - 如果 Entity 中有 `departmentId` 字段，会被自动拷贝到 VO
   - 无法精确控制输出字段

2. **隐式依赖**：
   - 字段映射关系不明确
   - 维护时容易遗漏

**正确做法**：

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    
    // 显式映射每个字段
    vo.setId(employee.getId());
    vo.setDeptId(employee.getDeptId());  // ✅ 显式映射
    // ... 其他字段
    
    return vo;
}
```

---

## 🛡️ 护栏机制

### 三层防护

```
┌─────────────────────────────────────────────────────────┐
│ 第 1 层：VO 层定义约束                                   │
│ - EmployeeVO 只定义白名单字段                            │
│ - 类注释明确禁止字段                                     │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 第 2 层：运行时护栏（ApiFieldWhitelistGuard）            │
│ - dev 环境：检测到禁止字段 → 抛异常                      │
│ - prod 环境：检测到禁止字段 → 记录日志                   │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 第 3 层：测试护栏（EmployeeApiWhitelistTest）            │
│ - 单元测试验证白名单                                     │
│ - CI/CD 自动执行                                         │
└─────────────────────────────────────────────────────────┘
```

### 护栏行为差异

| 环境 | 检测到禁止字段 | 行为 |
|------|---------------|------|
| **dev** | departmentId | 抛出 `IllegalStateException`，接口返回 500 |
| **test** | departmentId | 测试失败，CI/CD 中断 |
| **prod** | departmentId | 记录 error 日志，不中断服务 |

---

## 📚 相关文档

- [Employee 字段白名单实施总结](./EMPLOYEE_FIELD_WHITELIST_IMPLEMENTATION_SUMMARY.md)
- [Employee 字段白名单护栏说明](./EMPLOYEE_FIELD_WHITELIST_GUARD.md)
- [开发人工卡点 Checklist](./DEV_CHECKLIST.md)
- [API 字段命名规范](./API_FIELD_NAMING_RULES.md)

---

## 💡 最佳实践

### DO（推荐做法）

1. ✅ 新增字段先在 EmployeeVO 中定义
2. ✅ 使用显式字段映射（不用 BeanUtils 全量拷贝）
3. ✅ 字段命名使用驼峰风格
4. ✅ 枚举字段同时输出 code 和 name（如 `status` + `statusName`）
5. ✅ 本地开发时运行测试验证

### DON'T（禁止做法）

1. ❌ 不要在 VO 中添加重复字段（如 `deptId` + `departmentId`）
2. ❌ 不要使用下划线风格字段（如 `dept_id`）
3. ❌ 不要直接返回 Entity 或 Map
4. ❌ 不要绕过 VO 层直接输出数据
5. ❌ 不要在生产环境修改白名单规则

---

## 🔧 故障排查

### 问题 1：接口返回 500，日志显示 "Forbidden field detected"

**原因**：VO 中包含禁止字段

**解决步骤**：

1. 检查 EmployeeVO 是否重新添加了 `departmentId` 或 `idCardNo`
2. 检查 `convertToVO()` 是否使用了 BeanUtils 全量拷贝
3. 删除禁止字段，使用白名单字段替代
4. 重新运行测试验证

### 问题 2：测试失败，提示 "Forbidden field found in JSON"

**原因**：接口输出包含禁止字段

**解决步骤**：

1. 查看测试日志，确认是哪个禁止字段
2. 检查 EmployeeVO 定义
3. 检查 Service 层映射逻辑
4. 修复后重新运行测试

### 问题 3：前端报错，找不到 departmentId 字段

**原因**：前端仍在使用旧字段名

**解决步骤**：

1. 通知前端使用 `deptId` 替代 `departmentId`
2. 如需兼容，可在入参层使用 `@JsonAlias` 支持旧字段名
3. 但输出层必须只返回新字段名

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
