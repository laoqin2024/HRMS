# Employee 接口输出字段白名单

## 📋 文档目的

本文档定义 Employee 模块对外接口（EmployeeVO）的**输出字段白名单**，确保接口字段命名统一、无冗余、无歧义。

**核心原则**：同一含义只允许一个对外字段名，禁止双字段并存。

---

## ✅ 允许输出的字段（白名单）

### 基础信息

| 字段名 | 类型 | 说明 | 备注 |
|--------|------|------|------|
| `id` | Long | 员工 ID | 主键 |
| `employeeNo` | String | 工号 | 唯一标识 |
| `name` | String | 姓名 | - |
| `gender` | Integer | 性别代码 | 0-未知，1-男，2-女 |
| `genderName` | String | 性别名称 | 枚举 label |
| `birthDate` | LocalDate | 出生日期 | - |
| `age` | Integer | 年龄 | 派生字段，由 birthDate 计算 |
| `idCard` | String | 身份证号 | ✅ 统一使用 `idCard` |
| `phone` | String | 手机号 | - |
| `email` | String | 邮箱 | - |
| `address` | String | 地址 | - |

### 户籍信息

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `hukouProvince` | String | 户籍省份 |
| `hukouCity` | String | 户籍城市 |
| `hukouDistrict` | String | 户籍区县 |
| `hukouAddressDetail` | String | 户籍详细地址 |
| `hukouPostalCode` | String | 户籍邮编 |

### 现居信息

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `residenceProvince` | String | 现居省份 |
| `residenceCity` | String | 现居城市 |
| `residenceDistrict` | String | 现居区县 |
| `residenceAddressDetail` | String | 现居详细地址 |
| `residencePostalCode` | String | 现居邮编 |

### 联系人信息

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `mailingAddress` | String | 邮寄地址 |
| `emergencyContactName` | String | 紧急联系人姓名 |
| `emergencyContactPhone` | String | 紧急联系人电话 |
| `emergencyContactAddress` | String | 紧急联系人地址 |

### 工作信息

| 字段名 | 类型 | 说明 | 备注 |
|--------|------|------|------|
| `deptId` | Long | 部门 ID | ✅ 统一使用 `deptId` |
| `positionId` | Long | 职位 ID | - |
| `supervisorId` | Long | 上级 ID | - |
| `hireDate` | LocalDate | 入职日期 | - |
| `employmentType` | Integer | 用工类型代码 | 1-全职，2-兼职，3-实习，4-外包，5-劳务派遣 |
| `employmentTypeName` | String | 用工类型名称 | 枚举 label |
| `status` | Integer | 员工状态代码 | 1-在职，2-试用，3-停薪留职，4-离职 |
| `statusName` | String | 员工状态名称 | 枚举 label |
| `resignDate` | LocalDate | 离职日期 | - |
| `workLocation` | String | 工作地点 | - |

### 学历信息

| 字段名 | 类型 | 说明 | 备注 |
|--------|------|------|------|
| `education` | Integer | 学历代码 | 0-未知，1-初中及以下，2-高中/中专，3-大专，4-本科，5-硕士，6-博士 |
| `educationName` | String | 学历名称 | 枚举 label |
| `maritalStatus` | Integer | 婚姻状况代码 | 0-未知，1-未婚，2-已婚，3-离异，4-丧偶 |
| `maritalStatusName` | String | 婚姻状况名称 | 枚举 label |
| `graduationSchool` | String | 毕业院校 | - |
| `graduationDate` | LocalDate | 毕业日期 | - |
| `major` | String | 专业 | - |

### 系统信息

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `remark` | String | 备注 | - |
| `createTime` | LocalDateTime | 创建时间 | - |
| `updateTime` | LocalDateTime | 更新时间 | - |

---

## ❌ 禁止输出的字段（黑名单）

以下字段**禁止**出现在 EmployeeVO 中：

| 禁止字段名 | 原因 | 替代字段 |
|-----------|------|---------|
| `departmentId` | 与 `deptId` 重复，造成字段冗余 | 使用 `deptId` |
| `idCardNo` | 与 `idCard` 重复，造成字段冗余 | 使用 `idCard` |
| `dept_id` | 下划线风格，不符合驼峰命名规范 | 使用 `deptId` |
| `employment_type` | 下划线风格，不符合驼峰命名规范 | 使用 `employmentType` |
| 任何下划线风格字段 | 对外接口必须使用驼峰命名 | 转换为驼峰 |

---

## 🔄 入参兼容策略

### 兼容原则

**只允许"入参兼容"，不允许"输出兼容"**

- ✅ **入参兼容**：EmployeeSaveRequest 可以通过 `@JsonAlias` 接收历史字段名
- ❌ **输出禁止**：EmployeeVO 永远不输出历史字段名

### 兼容配置

在 `EmployeeSaveRequest.java` 中配置：

```java
// 部门 ID：对外标准字段名为 deptId，兼容历史字段名 departmentId
@JsonAlias({"departmentId"})
private Long deptId;

// 身份证号：对外标准字段名为 idCard，兼容历史字段名 idCardNo
@JsonAlias({"idCardNo"})
private String idCard;
```

### 兼容效果

前端可以传入以下任意字段名，后端都能正确接收：

| 前端传入 | 后端接收字段 | 是否支持 |
|---------|-------------|---------|
| `deptId` | `deptId` | ✅ 标准字段名 |
| `departmentId` | `deptId` | ✅ 通过 @JsonAlias 兼容 |
| `idCard` | `idCard` | ✅ 标准字段名 |
| `idCardNo` | `idCard` | ✅ 通过 @JsonAlias 兼容 |

---

## 🛡️ 防回退机制

### 集成测试

已创建 `EmployeeApiOutputTest.java` 集成测试，确保：

1. **输出收敛**：`/api/employee/list` 和 `/api/employee/{id}` 只返回 `deptId` 和 `idCard`
2. **禁止双字段**：响应 JSON 中不包含 `departmentId` 和 `idCardNo`
3. **入参兼容**：传入 `departmentId` 和 `idCardNo` 能正常保存

### 测试命令

```bash
# 运行集成测试
mvn test -Dtest=EmployeeApiOutputTest

# 预期输出
✅ 测试 1 通过：员工列表接口输出中只包含 deptId 和 idCard
✅ 测试 2 通过：员工详情接口输出中只包含 deptId 和 idCard
✅ 测试 3 通过：传入 departmentId 能通过 @JsonAlias 正常保存
✅ 测试 4 通过：传入 idCardNo 能通过 @JsonAlias 正常保存
```

---

## 📐 字段命名规范

### 驼峰命名规则

所有对外接口字段必须使用**小驼峰命名法**（lowerCamelCase）：

- ✅ 正确：`deptId`、`employmentType`、`hukouProvince`
- ❌ 错误：`dept_id`、`employment_type`、`hukou_province`

### 枚举字段命名规则

枚举字段必须同时输出**代码字段**和**名称字段**：

- 代码字段：`xxxCode` 或直接 `xxx`（例如：`status`、`gender`）
- 名称字段：`xxxName`（例如：`statusName`、`genderName`）

示例：

```json
{
  "status": 1,
  "statusName": "在职",
  "gender": 1,
  "genderName": "男"
}
```

---

## 🔍 验收检查清单

每次修改 EmployeeVO 后，必须完成以下检查：

- [ ] **VO 字段检查**：EmployeeVO 中不包含 `departmentId` 和 `idCardNo`
- [ ] **Service 映射检查**：`convertToVO()` 方法只设置 `vo.setDeptId()`，不设置 `vo.setDepartmentId()`
- [ ] **接口输出检查**：调用 `/api/employee/list`，确认返回 JSON 中只有 `deptId` 和 `idCard`
- [ ] **集成测试检查**：运行 `EmployeeApiOutputTest`，确认所有测试通过
- [ ] **前端兼容检查**：前端传入 `departmentId` 和 `idCardNo` 能正常保存

---

## 📚 相关文档

- [API 字段命名规范](./API_FIELD_NAMING_RULES.md)
- [开发人工卡点 Checklist](./DEV_CHECKLIST.md)
- [员工部门字段验收](./EMPLOYEE_DEPT_FIELD_ACCEPTANCE.md)
- [枚举字典规范](./ENUM_DICT_RULES.md)

---

## 🎯 总结

### 核心要点

1. **对外统一**：`deptId`（不是 `departmentId`）、`idCard`（不是 `idCardNo`）
2. **入参兼容**：通过 `@JsonAlias` 支持历史字段名
3. **输出唯一**：EmployeeVO 永远不输出历史字段名
4. **驼峰命名**：所有对外字段使用小驼峰命名法
5. **防回退测试**：集成测试确保字段收敛不回退

### 维护原则

> **现在多输出一个字段，是在给未来挖坑**  
> **现在多删一个字段，是在帮未来省时间**

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
