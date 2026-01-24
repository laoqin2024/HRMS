# Employee 接口白名单收敛方案

## 📋 文档目的

本文档定义 Employee 模块的**白名单收敛策略**，确保入参/出参字段完全可控，彻底避免 `deptId/departmentId`、`idCard/idCardNo` 等重复字段再次出现。

**核心原则**：白名单策略 + 显式映射 + 运行时护栏

---

## 🎯 收敛目标

### 问题现状

- ✅ 入参 payload 已统一用 `deptId` / `idCard`（无 `departmentId` / `idCardNo`）
- ⚠️ 出参偶发出现 `departmentId`（历史问题已出现过）
- ⚠️ 缺乏工程级护栏，容易回归

### 解决方案

1. **出参白名单**：EmployeeVO 只允许白名单字段存在
2. **显式映射**：Service 层完全显式映射，禁止 BeanUtils 全量拷贝
3. **运行时护栏**：Controller 层 dev-only 字段检查，发现禁止字段立即报错
4. **入参增强**：增加业务规则校验（离职状态 + 离职日期联动）

---

## 📝 A) 出参白名单（EmployeeVO）

### 允许输出的字段（白名单）

#### 基础信息
- `id` - 员工 ID
- `employeeNo` - 工号
- `name` - 姓名
- `gender` - 性别代码（0-未知，1-男，2-女）
- `genderName` - 性别名称（枚举 label）
- `birthDate` - 出生日期
- `age` - 年龄（派生字段，由 birthDate 计算）
- `idCard` - 身份证号 ✅ **白名单字段**
- `phone` - 手机号
- `email` - 邮箱
- `address` - 地址

#### 户籍信息
- `hukouProvince` - 户籍省份
- `hukouCity` - 户籍城市
- `hukouDistrict` - 户籍区县
- `hukouAddressDetail` - 户籍详细地址
- `hukouPostalCode` - 户籍邮编

#### 现居信息
- `residenceProvince` - 现居省份
- `residenceCity` - 现居城市
- `residenceDistrict` - 现居区县
- `residenceAddressDetail` - 现居详细地址
- `residencePostalCode` - 现居邮编

#### 联系人信息
- `mailingAddress` - 邮寄地址
- `emergencyContactName` - 紧急联系人姓名
- `emergencyContactPhone` - 紧急联系人电话
- `emergencyContactAddress` - 紧急联系人地址

#### 工作信息
- `deptId` - 部门 ID ✅ **白名单字段**
- `positionId` - 职位 ID
- `supervisorId` - 上级 ID
- `hireDate` - 入职日期
- `employmentType` - 用工类型代码（1-全职，2-兼职，3-实习，4-外包，5-劳务派遣）
- `employmentTypeName` - 用工类型名称（枚举 label）
- `status` - 员工状态代码（1-在职，2-试用，3-停薪留职，4-离职）
- `statusName` - 员工状态名称（枚举 label）
- `resignDate` - 离职日期
- `workLocation` - 工作地点

#### 学历信息
- `education` - 学历代码（0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士）
- `educationName` - 学历名称（枚举 label）
- `maritalStatus` - 婚姻状况代码（0-未知，1-未婚，2-已婚，3-离异，4-丧偶）
- `maritalStatusName` - 婚姻状况名称（枚举 label）
- `graduationSchool` - 毕业院校
- `graduationDate` - 毕业日期
- `major` - 专业

#### 系统信息
- `remark` - 备注
- `createTime` - 创建时间
- `updateTime` - 更新时间

### 禁止输出的字段（黑名单）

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

## 🔧 B) Service 显式映射（最关键）

### 改造前（有风险）

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    BeanUtils.copyProperties(employee, vo);  // ❌ 风险：可能引入多余字段
    vo.setDeptId(employee.getDeptId());
    // ...
}
```

**风险点**：
1. BeanUtils 会自动拷贝所有同名字段
2. 如果 Entity 中有 `departmentId` 字段（理论上不应该有），会被自动拷贝到 VO
3. 未来修改 VO 字段时，容易遗漏清理

### 改造后（完全可控）

```java
private EmployeeVO convertToVO(Employee employee) {
    EmployeeVO vo = new EmployeeVO();
    
    // ===== 显式字段映射白名单（完全可控）=====
    
    // 基础信息
    vo.setId(employee.getId());
    vo.setEmployeeNo(employee.getEmployeeNo());
    vo.setName(employee.getName());
    vo.setGender(employee.getGender());
    vo.setBirthDate(employee.getBirthDate());
    vo.setIdCard(employee.getIdCard());  // ✅ 只映射 idCard
    vo.setPhone(employee.getPhone());
    vo.setEmail(employee.getEmail());
    vo.setAddress(employee.getAddress());
    
    // 户籍信息
    vo.setHukouProvince(employee.getHukouProvince());
    vo.setHukouCity(employee.getHukouCity());
    vo.setHukouDistrict(employee.getHukouDistrict());
    vo.setHukouAddressDetail(employee.getHukouAddressDetail());
    vo.setHukouPostalCode(employee.getHukouPostalCode());
    
    // 现居信息
    vo.setResidenceProvince(employee.getResidenceProvince());
    vo.setResidenceCity(employee.getResidenceCity());
    vo.setResidenceDistrict(employee.getResidenceDistrict());
    vo.setResidenceAddressDetail(employee.getResidenceAddressDetail());
    vo.setResidencePostalCode(employee.getResidencePostalCode());
    
    // 联系人信息
    vo.setMailingAddress(employee.getMailingAddress());
    vo.setEmergencyContactName(employee.getEmergencyContactName());
    vo.setEmergencyContactPhone(employee.getEmergencyContactPhone());
    vo.setEmergencyContactAddress(employee.getEmergencyContactAddress());
    
    // 工作信息
    vo.setDeptId(employee.getDeptId());  // ✅ 只映射 deptId
    vo.setPositionId(employee.getPositionId());
    vo.setSupervisorId(employee.getSupervisorId());
    vo.setHireDate(employee.getHireDate());
    vo.setEmploymentType(employee.getEmploymentType());
    vo.setStatus(employee.getStatus());
    vo.setResignDate(employee.getResignDate());
    vo.setWorkLocation(employee.getWorkLocation());
    
    // 学历信息
    vo.setEducation(employee.getEducation());
    vo.setMaritalStatus(employee.getMaritalStatus());
    vo.setGraduationSchool(employee.getGraduationSchool());
    vo.setGraduationDate(employee.getGraduationDate());
    vo.setMajor(employee.getMajor());
    
    // 系统信息
    vo.setRemark(employee.getRemark());
    vo.setCreateTime(employee.getCreateTime());
    vo.setUpdateTime(employee.getUpdateTime());
    
    // ===== 派生字段计算 =====
    
    // 计算 age（派生字段）
    if (employee.getBirthDate() != null) {
        LocalDate birthDate = employee.getBirthDate();
        LocalDate now = LocalDate.now();
        vo.setAge(Period.between(birthDate, now).getYears());
    } else {
        vo.setAge(null);
    }
    
    // 注入枚举 label
    vo.setGenderName(EmployeeEnums.Gender.labelOf(employee.getGender()));
    vo.setEmploymentTypeName(EmployeeEnums.EmploymentType.labelOf(employee.getEmploymentType()));
    vo.setStatusName(EmployeeEnums.EmployeeStatus.labelOf(employee.getStatus()));
    vo.setEducationName(EmployeeEnums.Education.labelOf(employee.getEducation()));
    vo.setMaritalStatusName(EmployeeEnums.MaritalStatus.labelOf(employee.getMaritalStatus()));
    
    return vo;
}
```

**优势**：
1. ✅ 每个字段都经过显式审查和映射
2. ✅ 完全避免 BeanUtils 的隐式拷贝风险
3. ✅ 代码可读性更强，维护更容易
4. ✅ 未来修改 VO 字段时，编译器会提示错误

---

## 🛡️ C) Controller Dev-Only 防回归护栏

### 护栏实现（已完成）

在 `EmployeeController.list()` 和 `getById()` 中集成 `VOFieldGuard`：

```java
@GetMapping("/list")
public Result<List<EmployeeVO>> list() {
    List<EmployeeVO> list = employeeService.listVO();
    
    // ===== 防回归护栏（仅开发环境生效）=====
    VOFieldGuard.checkEmployeeVOList(list, environment);
    
    return Result.success(list);
}

@GetMapping("/{id}")
public Result<EmployeeVO> getById(@PathVariable Long id) {
    EmployeeVO employee = employeeService.getVOById(id);
    
    // ===== 防回归护栏（仅开发环境生效）=====
    VOFieldGuard.checkEmployeeVO(employee, environment);
    
    return Result.success(employee);
}
```

### 护栏触发效果

**开发环境（port=8080）**：

```bash
# 如果检测到 departmentId
ERROR - ❌ VO 字段护栏触发：检测到禁止字段 'departmentId' 出现在响应中！
请检查 EmployeeVO 是否重新添加了该字段，或 convertToVO() 是否使用了不安全的字段拷贝。

# 返回 500 Internal Server Error
java.lang.IllegalStateException: ❌ VO 字段护栏触发...
```

**生产环境（port≠8080）**：

```bash
# 如果检测到 departmentId
WARN - ❌ VO 字段护栏触发：检测到禁止字段 'departmentId' 出现在响应中！

# 返回 200 OK（不中断服务）
```

---

## 📥 D) 入参白名单（EmployeeSaveRequest）

### 入参字段策略

#### 标准字段（推荐使用）
- `deptId` - 部门 ID ✅ **标准字段**
- `idCard` - 身份证号 ✅ **标准字段**

#### 兼容字段（通过 @JsonAlias 支持）
- `departmentId` → 自动映射到 `deptId`
- `idCardNo` → 自动映射到 `idCard`

### 枚举字段校验

已实现以下枚举字段的范围校验：

| 字段 | 允许值 | 说明 |
|------|--------|------|
| `gender` | 0, 1, 2 | 0-未知，1-男，2-女 |
| `employmentType` | 1, 2, 3, 4, 5 | 1-全职，2-兼职，3-实习，4-外包，5-劳务派遣 |
| `status` | 1, 2, 3, 4 | 1-在职，2-试用，3-停薪留职，4-离职 |
| `education` | 0, 1, 2, 3, 4, 5, 6 | 0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士 |
| `maritalStatus` | 0, 1, 2, 3, 4 | 0-未知，1-未婚，2-已婚，3-离异，4-丧偶 |

### 业务规则校验（新增）

#### 规则 1：离职状态 + 离职日期联动

```java
// status=4(离职) 时要求 resignDate 非空
if (request.getStatus() == 4 && request.getResignDate() == null) {
    return "员工状态为离职时，离职日期不能为空";
}

// 非离职状态时 resignDate 必须为空
if (request.getStatus() != 4 && request.getResignDate() != null) {
    return "员工状态为非离职时，离职日期必须为空";
}
```

**效果**：
- ✅ 离职员工必须填写离职日期
- ✅ 在职员工不能填写离职日期
- ✅ 数据一致性得到保障

---

## 🧪 验收测试

### 测试 1：出参字段检查

```bash
# 启动后端服务
cd backend
mvn spring-boot:run

# 调用员工列表接口
curl http://localhost:8080/api/employee/list > response.json

# 检查 1：必须包含 deptId
grep -o '"deptId"' response.json | wc -l
# ✅ 预期：> 0

# 检查 2：不能包含 departmentId
grep -o '"departmentId"' response.json | wc -l
# ✅ 预期：0

# 检查 3：不能包含 idCardNo
grep -o '"idCardNo"' response.json | wc -l
# ✅ 预期：0

# 检查 4：不能包含下划线字段
grep -o '"dept_id"' response.json | wc -l
# ✅ 预期：0

grep -o '"employment_type"' response.json | wc -l
# ✅ 预期：0
```

### 测试 2：入参字段检查

```bash
# 测试标准字段名（deptId）
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试员工1",
    "employeeNo": "TEST001",
    "gender": 1,
    "deptId": 1,
    "positionId": 1,
    "hireDate": "2026-01-01",
    "employmentType": 1,
    "status": 1
  }'
# ✅ 预期：保存成功

# 测试兼容字段名（departmentId）
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试员工2",
    "employeeNo": "TEST002",
    "gender": 2,
    "departmentId": 1,
    "positionId": 1,
    "hireDate": "2026-01-01",
    "employmentType": 1,
    "status": 1
  }'
# ✅ 预期：保存成功（@JsonAlias 自动映射）
```

### 测试 3：业务规则校验

```bash
# 测试离职状态但未填写离职日期
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试员工3",
    "employeeNo": "TEST003",
    "gender": 1,
    "deptId": 1,
    "positionId": 1,
    "hireDate": "2026-01-01",
    "employmentType": 1,
    "status": 4
  }'
# ❌ 预期：返回 400，错误信息："员工状态为离职时，离职日期不能为空"

# 测试在职状态但填写了离职日期
curl -X POST http://localhost:8080/api/employee \
  -H "Content-Type: application/json" \
  -d '{
    "name": "测试员工4",
    "employeeNo": "TEST004",
    "gender": 1,
    "deptId": 1,
    "positionId": 1,
    "hireDate": "2026-01-01",
    "employmentType": 1,
    "status": 1,
    "resignDate": "2026-12-31"
  }'
# ❌ 预期：返回 400，错误信息："员工状态为非离职时，离职日期必须为空"
```

### 测试 4：护栏触发验证（可选）

```bash
# 临时在 EmployeeVO 中添加 departmentId 字段
# private Long departmentId;

# 调用接口
curl http://localhost:8080/api/employee/list

# ❌ 开发环境预期：
# HTTP 500 Internal Server Error
# 日志输出：ERROR - ❌ VO 字段护栏触发：检测到禁止字段 'departmentId'
```

---

## 📊 收敛效果总结

### 字段收敛对比

| 字段含义 | 改造前 | 改造后 | 状态 |
|---------|--------|--------|------|
| 部门 ID | `deptId` + `departmentId` | 只有 `deptId` | ✅ 已收敛 |
| 身份证号 | `idCard` + `idCardNo` | 只有 `idCard` | ✅ 已收敛 |
| 命名风格 | 驼峰 + 下划线混用 | 统一驼峰 | ✅ 已统一 |
| 字段映射 | BeanUtils 自动拷贝 | 显式白名单映射 | ✅ 已加固 |
| 运行时护栏 | 无 | Dev-only 检查 | ✅ 已实现 |
| 业务规则 | 无 | 离职状态联动校验 | ✅ 已增强 |

### 架构层次

```
┌─────────────────────────────────────────────────────────┐
│ 数据库层（DB）                                           │
│ dept_id, id_card (下划线风格)                            │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 实体层（Entity）                                         │
│ deptId, idCard (驼峰风格)                                │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 服务层（Service）                                        │
│ convertToVO() - 显式字段映射白名单                       │
│ ✅ vo.setDeptId(employee.getDeptId())                   │
│ ✅ vo.setIdCard(employee.getIdCard())                   │
│ ❌ 不使用 BeanUtils.copyProperties()                    │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ VO 层（输出）                                            │
│ EmployeeVO - 白名单字段                                  │
│ ✅ deptId, idCard                                        │
│ ❌ 禁止 departmentId, idCardNo                           │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ Controller 层（防回归护栏）                              │
│ VOFieldGuard.checkEmployeeVOList(list, env)             │
│ - 开发环境：检测到禁止字段 → 抛异常                      │
│ - 生产环境：检测到禁止字段 → 记录日志                    │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ API JSON 输出                                            │
│ {"deptId": 1, "idCard": "..."}                          │
│ ✅ 只输出白名单字段                                      │
└─────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│ API JSON 输入                                            │
│ {"deptId": 1} 或 {"departmentId": 1}                    │
│ ✅ 标准字段 + @JsonAlias 兼容                            │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ 入参层（Request）                                        │
│ EmployeeSaveRequest                                      │
│ @JsonAlias({"departmentId"}) private Long deptId;       │
│ @JsonAlias({"idCardNo"}) private String idCard;         │
└─────────────────────────────────────────────────────────┘
                          ↓
┌─────────────────────────────────────────────────────────┐
│ Controller 层（业务规则校验）                            │
│ validateEnumFields(request)                              │
│ - 枚举范围校验                                           │
│ - 离职状态 + 离职日期联动校验                            │
└─────────────────────────────────────────────────────────┘
```

---

## ✅ 验收清单

- [x] **VO 层**：EmployeeVO 只包含白名单字段，不包含 `departmentId` 和 `idCardNo`
- [x] **Service 层**：`convertToVO()` 使用显式字段映射白名单（60+ 行）
- [x] **Controller 层**：`list()` 和 `getById()` 集成护栏检查
- [x] **入参增强**：增加离职状态 + 离职日期联动校验
- [x] **文档**：创建白名单收敛方案文档
- [ ] **测试验证**：调用接口，确认响应中不包含禁止字段（需手工执行）
- [ ] **业务规则验证**：测试离职状态校验逻辑（需手工执行）

---

## 📚 相关文档

- [VO 字段护栏实现说明](./EMPLOYEE_FIELD_GUARD_IMPLEMENTATION.md)
- [VO 输出白名单](./EMPLOYEE_VO_OUTPUT_WHITELIST.md)
- [开发人工卡点 Checklist](./DEV_CHECKLIST.md)
- [API 字段命名规范](./API_FIELD_NAMING_RULES.md)

---

## 💡 维护建议

### 新增字段时

1. **检查白名单**：确认新字段是否在白名单中
2. **更新 VO**：在 EmployeeVO 中添加字段定义
3. **更新 Service**：在 `convertToVO()` 中添加显式映射
4. **更新文档**：在本文档中更新白名单清单

### 修改字段时

1. **检查影响范围**：Entity → VO → Service → Controller
2. **更新显式映射**：确保 `convertToVO()` 中的映射逻辑正确
3. **运行测试**：确保护栏不会触发
4. **更新文档**：同步更新本文档

### 删除字段时

1. **从 VO 删除**：删除 EmployeeVO 中的字段定义
2. **从 Service 删除**：删除 `convertToVO()` 中的映射逻辑
3. **更新文档**：从白名单中移除该字段
4. **运行测试**：确保编译通过

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
