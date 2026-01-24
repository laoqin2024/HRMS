# HRMS API 字段命名规范

**版本**: V1.0  
**发布日期**: 2026-01-23  
**适用范围**: 所有对外 API 接口

---

## 一、核心原则

### 1.1 字段命名一致性

**规则**: 数据库字段名、Entity 字段名、VO 字段名、API 输出字段名必须保持一致。

**示例**:

| 层级 | 字段名 | 说明 |
|-----|-------|------|
| 数据库 | `dept_id` | 下划线命名 |
| Entity | `deptId` | 驼峰命名（通过 @TableField 映射） |
| VO | `deptId` | 驼峰命名 |
| API 输出 | `deptId` | JSON 字段名 |

**禁止**: 同一个字段在不同层级使用不同名称（如数据库用 `dept_id`，API 输出用 `departmentId`）

---

### 1.2 禁止重复字段

**规则**: API 输出中禁止同时包含表示相同含义的多个字段。

**反例**:

```json
{
  "deptId": 1,
  "departmentId": 1  // ❌ 禁止：与 deptId 重复
}
```

**正例**:

```json
{
  "deptId": 1  // ✅ 正确：只保留一个字段
}
```

---

## 二、部门字段规范（重点）

### 2.1 统一使用 deptId

**强制规则**: 所有涉及部门 ID 的字段，统一使用 `deptId`，禁止使用 `departmentId`。

**适用范围**:
- ✅ 员工模块：`Employee.deptId`
- ✅ 岗位模块：`Position.deptId`
- ✅ 异动模块：`EmployeeEvent` 快照中使用 `deptId`
- ✅ 所有 VO/DTO：统一使用 `deptId`

**历史遗留**: `departmentId` 已在 V3.0.8 版本中彻底移除，禁止重新添加。

---

### 2.2 前端兼容策略

**过渡期兼容**（仅限前端）:

```javascript
// ✅ 允许：前端做兜底兼容（防止缓存问题）
formData.deptId = row.deptId ?? row.departmentId ?? null
```

**后端禁止**:

```java
// ❌ 禁止：后端不允许输出 departmentId
vo.setDepartmentId(employee.getDeptId());
```

---

## 三、工程级防回退措施

### 3.1 自动化测试

**文件**: `backend/src/test/java/com/hrms/core/employee/controller/EmployeeApiOutputTest.java`

**测试内容**:
- 断言 `/api/employee/list` 响应中不包含 `"departmentId"` 字符串
- 断言响应中包含 `"deptId"` 字符串

**运行方式**:

```bash
cd backend
mvn test -Dtest=EmployeeApiOutputTest
```

**CI/CD 集成**: 建议在 CI/CD 流程中自动运行此测试，防止回退。

---

### 3.2 Code Review 检查清单

在 Code Review 时，必须检查以下项：

- [ ] 新增 VO 字段是否与数据库字段名一致
- [ ] 是否存在重复字段（如 `deptId` 和 `departmentId` 同时存在）
- [ ] 是否使用了已废弃的字段名（如 `departmentId`）
- [ ] Service 层 `convertToVO()` 是否正确映射字段
- [ ] 前端是否使用了统一的字段名

---

### 3.3 Linter 规则（可选）

如果项目使用 Checkstyle 或 SonarQube，可添加以下规则：

```xml
<!-- 禁止在 VO 类中定义 departmentId 字段 -->
<module name="RegexpSinglelineJava">
  <property name="format" value="private\s+Long\s+departmentId"/>
  <property name="message" value="禁止使用 departmentId 字段，请使用 deptId"/>
  <property name="ignoreComments" value="true"/>
</module>
```

---

## 四、字段命名最佳实践

### 4.1 缩写规则

| 完整单词 | 推荐缩写 | 禁止缩写 | 说明 |
|---------|---------|---------|------|
| department | dept | dep, depart | 部门 |
| position | position | pos | 岗位（不缩写） |
| employee | employee | emp | 员工（不缩写） |
| supervisor | supervisor | sup | 上级（不缩写） |

**原则**: 
- 常用词可缩写（如 `dept`）
- 不常用词不缩写（避免歧义）
- 一旦确定缩写，全项目统一使用

---

### 4.2 ID 字段命名

**规则**: 外键字段名 = 关联表名（缩写） + `Id`

**示例**:

| 关联表 | 外键字段名 | 说明 |
|-------|-----------|------|
| sys_department | `deptId` | 部门 ID |
| sys_position | `positionId` | 岗位 ID |
| sys_employee | `supervisorId` | 上级员工 ID |

**禁止**: 使用完整表名作为字段名（如 `departmentId`，应使用 `deptId`）

---

### 4.3 枚举字段命名

**规则**: 枚举字段使用完整单词，不缩写

**示例**:

| 字段 | 类型 | 说明 |
|-----|------|------|
| `gender` | Integer | 性别（不缩写为 sex） |
| `employmentType` | Integer | 用工类型 |
| `maritalStatus` | Integer | 婚姻状况 |
| `education` | Integer | 学历 |

---

## 五、违规处理

### 5.1 发现违规

如果发现以下情况，视为违规：

1. VO 中定义了 `departmentId` 字段
2. Service 层调用了 `setDepartmentId()`
3. API 输出中包含 `departmentId` 字段
4. 同一字段在不同层级使用不同名称

### 5.2 修复流程

1. **立即修复**: 删除 `departmentId` 字段，统一使用 `deptId`
2. **运行测试**: 执行 `EmployeeApiOutputTest` 确认修复成功
3. **前端兼容**: 如需兼容，仅在前端做兜底处理
4. **文档更新**: 更新相关 API 文档

---

## 六、FAQ

### Q1: 为什么要统一使用 deptId 而不是 departmentId？

**A**: 
1. 数据库字段为 `dept_id`，Entity 映射为 `deptId`，保持一致性
2. `dept` 是行业通用缩写，简洁明了
3. 避免字段冗余（之前同时输出 `deptId` 和 `departmentId`）

### Q2: 前端已经使用了 departmentId，如何兼容？

**A**: 
1. 后端统一输出 `deptId`
2. 前端做兜底兼容：`row.deptId ?? row.departmentId ?? null`
3. 逐步迁移前端代码，最终统一使用 `deptId`

### Q3: 如果新增其他模块，如何确定字段名？

**A**: 
1. 参考数据库字段名（下划线转驼峰）
2. 遵循本文档的缩写规则
3. 在 Code Review 时确认字段名一致性

---

## 七、相关文档

- [枚举/字典工程规范](./ENUM_DICT_RULES.md)
- [Flyway 迁移规则](../backend/src/main/resources/db/MIGRATION_RULES.md)
- [员工模块枚举收敛自检报告](./EMPLOYEE_ENUM_REGRESSION.md)

---

**文档维护**: 后端架构师  
**最后更新**: 2026-01-23  
**下次审查**: 每季度审查一次
