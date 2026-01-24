# Employee 部门字段收敛验收清单

**版本**: V3.0.8  
**发布日期**: 2026-01-23  
**验收目标**: 确保 API 输出只保留 deptId，彻底移除 departmentId

---

## 验收步骤

### 1) 后端接口验收

**操作**:

```bash
# 调用员工列表接口
curl -X GET http://localhost:8080/api/employee/list \
  -H "Authorization: Bearer YOUR_TOKEN" \
  | jq '.'
```

**验收标准**:

- ✅ 响应 JSON 中**不存在** `"departmentId"` 字段
- ✅ 响应 JSON 中**存在** `"deptId"` 字段
- ✅ `deptId` 的值为数字（如 `"deptId": 1`）

**预期输出示例**:

```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "name": "张三",
      "deptId": 1,
      "positionId": 2
    }
  ]
}
```

**失败处理**: 如果响应中包含 `departmentId`，说明修复不完整，需检查：
- `EmployeeVO.java` 是否还有 `departmentId` 字段
- `EmployeeServiceImpl.convertToVO()` 是否调用了 `setDepartmentId()`

---

### 2) 前端页面验收

**操作**:

1. 打开员工管理页面
2. 点击某个员工的"编辑"按钮
3. 检查部门下拉框是否正确选中
4. 打开浏览器 Network 面板
5. 点击"保存"按钮

**验收标准**:

- ✅ 部门下拉框正确选中（不是空白）
- ✅ Request Payload 中**只包含** `deptId`，**不包含** `departmentId`
- ✅ 响应 `code: 200, message: "更新成功"`

**预期 Payload**:

```json
{
  "id": 1,
  "name": "张三",
  "deptId": 1,
  "positionId": 2
}
```

**失败处理**: 如果下拉框未选中，检查 `fillForm()` 中的兜底逻辑是否正确。

---

### 3) 数据库验收

**操作**:

```bash
# 编辑员工并保存后，检查数据库
mysql -u root -p hrms_db -e "
SELECT id, name, dept_id, position_id 
FROM sys_employee 
WHERE id = 1;
"
```

**验收标准**:

- ✅ `dept_id` 字段正确更新
- ✅ 数据库中不存在 `department_id` 字段（只有 `dept_id`）

**预期输出**:

```
+----+------+---------+-------------+
| id | name | dept_id | position_id |
+----+------+---------+-------------+
|  1 | 张三 |       1 |           2 |
+----+------+---------+-------------+
```

---

### 4) 防回退验收

**操作**:

```bash
# 运行集成测试
cd backend
mvn test -Dtest=EmployeeApiOutputTest

# 或使用 IDE 运行测试
```

**验收标准**:

- ✅ 测试通过（绿色）
- ✅ 控制台输出：`✅ 防回退测试通过：员工列表接口输出中不包含 departmentId 字段`

**预期输出**:

```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.hrms.core.employee.controller.EmployeeApiOutputTest
✅ 防回退测试通过：员工列表接口输出中不包含 departmentId 字段
✅ 防回退测试通过：员工详情接口输出中不包含 departmentId 字段
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

**失败处理**: 如果测试失败，说明有人重新添加了 `departmentId` 字段，需立即修复。

---

## 验收通过标准

所有 4 个验收步骤全部通过（✅），即可认为部门字段收敛成功。

---

## 回滚方案

如果发现严重问题，执行以下步骤：

```bash
# 1. 回滚代码到 V3.0.7
git revert <V3.0.8_commit_hash>

# 2. 重启应用
./restart.sh

# 3. 前端清除缓存
# 提示用户清除浏览器缓存或强制刷新（Ctrl+F5）
```

**注意**: 数据库无需回滚（本次修改未涉及数据库结构变更）。

---

**验收负责人**: QA + 后端架构师  
**验收日期**: 2026-01-23
