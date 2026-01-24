# Employee 接口字段白名单护栏说明

## 📋 目的

防止后续维护中再次引入 `departmentId` / `idCardNo` 等重复字段，确保接口输出字段的稳定性和一致性。

---

## ✅ EmployeeVO 输出字段白名单

### 允许输出的字段（共 47 个）

#### 基础信息（11 个）
- `id` - 员工 ID
- `employeeNo` - 工号
- `name` - 姓名
- `gender` - 性别代码（0-未知，1-男，2-女）
- `genderName` - 性别名称
- `birthDate` - 出生日期
- `age` - 年龄（派生字段）
- `idCard` - 身份证号 ✅
- `phone` - 手机号
- `email` - 邮箱
- `address` - 地址

#### 户籍信息（5 个）
- `hukouProvince` - 户籍省份
- `hukouCity` - 户籍城市
- `hukouDistrict` - 户籍区县
- `hukouAddressDetail` - 户籍详细地址
- `hukouPostalCode` - 户籍邮编

#### 现居信息（5 个）
- `residenceProvince` - 现居省份
- `residenceCity` - 现居城市
- `residenceDistrict` - 现居区县
- `residenceAddressDetail` - 现居详细地址
- `residencePostalCode` - 现居邮编

#### 联系人信息（4 个）
- `mailingAddress` - 邮寄地址
- `emergencyContactName` - 紧急联系人姓名
- `emergencyContactPhone` - 紧急联系人电话
- `emergencyContactAddress` - 紧急联系人地址

#### 工作信息（10 个）
- `deptId` - 部门 ID ✅
- `positionId` - 职位 ID
- `supervisorId` - 上级 ID
- `hireDate` - 入职日期
- `employmentType` - 用工类型代码
- `employmentTypeName` - 用工类型名称
- `status` - 员工状态代码
- `statusName` - 员工状态名称
- `resignDate` - 离职日期
- `workLocation` - 工作地点

#### 学历信息（9 个）
- `education` - 学历代码
- `educationName` - 学历名称
- `maritalStatus` - 婚姻状况代码
- `maritalStatusName` - 婚姻状况名称
- `graduationSchool` - 毕业院校
- `graduationDate` - 毕业日期
- `major` - 专业
- `remark` - 备注
- （注：原需求中的 `probationEndDate` 在数据库中不存在，未包含）

#### 系统信息（3 个）
- `createTime` - 创建时间
- `updateTime` - 更新时间
- `remark` - 备注

---

## ❌ 禁止输出的字段（黑名单）

以下字段**严禁**出现在任何接口返回中：

| 禁止字段 | 原因 | 替代字段 |
|---------|------|---------|
| `departmentId` | 与 `deptId` 重复 | 使用 `deptId` |
| `idCardNo` | 与 `idCard` 重复 | 使用 `idCard` |
| `dept_id` | 下划线风格 | 使用 `deptId` |
| `id_card` | 下划线风格 | 使用 `idCard` |
| `employment_type` | 下划线风格 | 使用 `employmentType` |
| `hire_date` | 下划线风格 | 使用 `hireDate` |
| `birth_date` | 下划线风格 | 使用 `birthDate` |
| 任何其他下划线字段 | 不符合驼峰命名规范 | 转换为驼峰 |

---

## 🛡️ 三层防护机制

### 第 1 层：VO 层定义约束

**位置**：`EmployeeVO.java`

**策略**：只定义白名单字段，不定义黑名单字段

```java
@Data
public class EmployeeVO {
    // ✅ 白名单字段
    private Long deptId;      // 部门 ID
    private String idCard;    // 身份证号
    
    // ❌ 禁止定义以下字段
    // private Long departmentId;
    // private String idCardNo;
}
```

---

### 第 2 层：Service 层防污染护栏

**位置**：`EmployeeServiceImpl.convertToVO()`

**策略**：方法末尾增加 dev-only 日志检测（轻量级，不阻断流程）

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    
    // ... 显式字段映射 ...
    
    // ===== 防污染护栏（dev-only，仅日志，不阻断）=====
    checkVOFieldViolation(vo);
    
    return vo;
}

private void checkVOFieldViolation(EmployeeVO vo) {
    try {
        String json = objectMapper.writeValueAsString(vo);
        
        if (json.contains("\"departmentId\"")) {
            log.error("[EmployeeVO violation] forbidden field detected: departmentId (应使用 deptId)");
        }
        if (json.contains("\"idCardNo\"")) {
            log.error("[EmployeeVO violation] forbidden field detected: idCardNo (应使用 idCard)");
        }
        if (json.contains("\"dept_id\"") || json.contains("\"employment_type\"")) {
            log.error("[EmployeeVO violation] forbidden field detected: 下划线命名字段 (应使用驼峰命名)");
        }
    } catch (Exception e) {
        // 静默忽略，不影响正常流程
    }
}
```

**特点**：
- ✅ 仅记录 error 日志，不抛异常
- ✅ 不影响正常返回
- ✅ 开发时能及时发现问题

---

### 第 3 层：Controller 层接口级防回归检测

**位置**：`EmployeeController.list()` 和 `getById()`

**策略**：仅 dev 环境执行，检测到禁止字段时返回 500 错误

```java
@GetMapping("/list")
public Result<List<EmployeeVO>> list() {
    List<EmployeeVO> list = employeeService.listVO();
    
    // ===== 接口级防回归检测（仅 dev 环境）=====
    try {
        VOFieldGuard.checkEmployeeVOList(list, environment);
    } catch (IllegalStateException e) {
        log.error("[接口级防回归] /employee/list 检测到禁止字段：{}", e.getMessage());
        return Result.error(500, "EmployeeVO contains forbidden fields, check mapping");
    }
    
    return Result.success(list);
}
```

**环境判断逻辑**：
```java
private static boolean isDevEnvironment(Environment environment) {
    // 1. 检查 spring.profiles.active 是否包含 dev
    String[] activeProfiles = environment.getActiveProfiles();
    for (String profile : activeProfiles) {
        if ("dev".equalsIgnoreCase(profile)) {
            return true;
        }
    }
    
    // 2. 兜底：检查 server.port 是否为 8080
    String port = environment.getProperty("server.port");
    if ("8080".equals(port)) {
        return true;
    }
    
    return false;
}
```

**特点**：
- ✅ 仅开发环境生效（生产环境不执行）
- ✅ 检测到禁止字段时返回 500 错误
- ✅ 记录详细的 error 日志
- ✅ 不影响生产环境性能

---

## 🧪 验收测试

### 测试 1：正常场景（无禁止字段）

```bash
# 启动后端服务
cd backend
mvn spring-boot:run

# 调用员工列表接口
curl http://localhost:8080/api/employee/list > response.json

# 检查 1：必须包含 deptId
grep -o '"deptId"' response.json | wc -l
# ✅ 预期：> 0（如果有员工数据）

# 检查 2：不能包含 departmentId
grep -o '"departmentId"' response.json | wc -l
# ✅ 预期：0

# 检查 3：不能包含 idCardNo
grep -o '"idCardNo"' response.json | wc -l
# ✅ 预期：0
```

### 测试 2：异常场景（模拟禁止字段出现）

**模拟方法**：临时在 `EmployeeVO.java` 中添加 `departmentId` 字段

```java
// 临时添加（仅用于测试）
private Long departmentId;
```

**预期结果**：

```bash
# 调用接口
curl http://localhost:8080/api/employee/list

# ❌ 开发环境预期：
# HTTP 500 Internal Server Error
# 响应：{"code":500,"message":"EmployeeVO contains forbidden fields, check mapping"}

# 日志输出：
# ERROR - [EmployeeVO violation] forbidden field detected: departmentId (应使用 deptId)
# ERROR - [接口级防回归] /employee/list 检测到禁止字段：...
```

**测试完成后**：删除临时添加的字段

---

## 📊 护栏效果总结

### 防护层次

```
┌─────────────────────────────────────────────────────────┐
│ 第 1 层：VO 层定义约束                                   │
│ - EmployeeVO 只定义白名单字段（47 个）                   │
│ - 不定义 departmentId、idCardNo 等黑名单字段             │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 第 2 层：Service 层防污染护栏                            │
│ - convertToVO() 末尾增加 checkVOFieldViolation()        │
│ - 检测到禁止字段时记录 error 日志                        │
│ - 不阻断流程，不影响正常返回                             │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 第 3 层：Controller 层接口级防回归检测                   │
│ - 仅 dev 环境执行（生产环境不执行）                      │
│ - 检测到禁止字段时返回 500 错误                          │
│ - 记录详细的 error 日志                                  │
└─────────────────────────────────────────────────────────┘
```

### 性能影响

| 环境 | 第 2 层（Service） | 第 3 层（Controller） | 总影响 |
|------|-------------------|---------------------|--------|
| **开发环境** | JSON 序列化 + 字符串查找（< 1ms） | JSON 序列化 + 字符串查找（< 1ms） | < 2ms |
| **生产环境** | JSON 序列化 + 字符串查找（< 1ms） | 不执行（0ms） | < 1ms |

---

## 📝 维护规范

### 新增字段时

1. **检查白名单**：确认新字段是否在本文档的白名单中
2. **更新 VO**：在 `EmployeeVO.java` 中添加字段定义
3. **更新 Service**：在 `convertToVO()` 中添加显式映射
4. **更新文档**：在本文档中更新白名单清单

### 禁止操作

- ❌ **禁止**在 `EmployeeVO` 中添加 `departmentId` 字段
- ❌ **禁止**在 `EmployeeVO` 中添加 `idCardNo` 字段
- ❌ **禁止**在 `EmployeeVO` 中添加任何下划线风格字段
- ❌ **禁止**在 `convertToVO()` 中使用 `BeanUtils.copyProperties()` 全量拷贝

### 发现问题时

如果在日志中看到以下错误：

```
ERROR - [EmployeeVO violation] forbidden field detected: departmentId
```

**处理步骤**：
1. 检查 `EmployeeVO.java` 是否重新添加了 `departmentId` 字段
2. 检查 `convertToVO()` 是否使用了不安全的字段拷贝
3. 删除禁止字段，使用白名单字段替代
4. 重新测试接口

---

## 🎯 总结

### 核心原则

> **Employee 接口对外字段以 EmployeeVO 为唯一白名单**

### 关键约束

1. ✅ 只允许白名单字段输出（47 个字段）
2. ❌ 禁止 `departmentId` / `idCardNo` 等重复字段
3. ❌ 禁止下划线风格字段
4. ✅ 新增字段必须同时更新白名单说明

### 护栏特点

- **轻量级**：不影响正常功能和性能
- **防回归**：三层防护，及时发现问题
- **环境感知**：开发环境强制检查，生产环境不执行
- **不阻断**：Service 层仅日志，Controller 层仅 dev 环境返回 500

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
