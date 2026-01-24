# V3.0.5 枚举收敛 - 快速验收检查清单

**验收人：** _______________  
**验收日期：** _______________  
**环境：** ⬜ 开发 ⬜ 测试 ⬜ 生产

---

## ✅ 验收检查项（逐项勾选）

### 1. Flyway 迁移验证

```bash
# 启动后端
cd backend && mvn spring-boot:run
```

**检查启动日志：**
- ⬜ 出现 "Successfully applied 1 migration"
- ⬜ 无 "checksum mismatch" 错误
- ⬜ 应用正常启动（无异常）

**检查迁移记录：**
```sql
SELECT version, success FROM flyway_schema_history WHERE version = '3.0.5';
```
- ⬜ `version = '3.0.5'`
- ⬜ `success = 1`

---

### 2. 数据库字段类型验证

```sql
SHOW COLUMNS FROM sys_employee WHERE Field IN ('gender', 'employment_type', 'status');
```

**检查结果：**
- ⬜ gender: `tinyint`, `NO`, default `0`
- ⬜ employment_type: `tinyint`, `NO`, default `1`
- ⬜ status: `tinyint`, `NO`, default `1`

---

### 3. 数据完整性验证

```sql
-- 非法值统计（均应为 0）
SELECT COUNT(*) FROM sys_employee WHERE gender NOT IN (0, 1, 2);
SELECT COUNT(*) FROM sys_employee WHERE employment_type NOT IN (1, 2, 3, 4, 5);
SELECT COUNT(*) FROM sys_employee WHERE status NOT IN (1, 2, 3, 4);
```

**检查结果：**
- ⬜ 非法 gender 值：0 条
- ⬜ 非法 employment_type 值：0 条
- ⬜ 非法 status 值：0 条

---

### 4. 后端 API 验证

```bash
curl http://localhost:8080/api/employee/list
```

**检查响应：**
- ⬜ HTTP 状态码：200
- ⬜ `code: 200`
- ⬜ 包含 `genderName` 字段（String）
- ⬜ 包含 `employmentTypeName` 字段（String）
- ⬜ 包含 `statusName` 字段（String）
- ⬜ `gender`/`employmentType`/`status` 为数字（Integer）

**示例响应：**
```json
{
  "code": 200,
  "data": [{
    "gender": 1,
    "genderName": "男",
    "employmentType": 1,
    "employmentTypeName": "全职",
    "status": 1,
    "statusName": "在职"
  }]
}
```

---

### 5. 前端列表显示验证

访问：`http://localhost:5173/employee`

**检查列表：**
- ⬜ 性别列显示中文（男/女/未知）
- ⬜ 用工类型列显示中文（全职/兼职/实习/外包/劳务派遣）
- ⬜ 状态列显示中文（在职/试用/停薪留职/离职）
- ⬜ 无显示为数字（0/1/2）的情况
- ⬜ 空值显示为"-"

---

### 6. 前端新增员工验证

**操作步骤：**
1. 点击"新增员工"
2. 填写表单（选择性别/用工类型/状态）
3. 点击"确定"保存

**检查结果：**
- ⬜ 下拉框显示中文选项
- ⬜ 保存成功（无 500 错误）
- ⬜ 刷新列表，新增数据显示正确

**Network 验证（F12 → Network）：**
```json
// Request Payload
{
  "gender": 1,           // ⬜ Number 类型（不带引号）
  "employmentType": 1,   // ⬜ Number 类型
  "status": 1            // ⬜ Number 类型
}
```

---

### 7. 前端编辑回显验证

**操作步骤：**
1. 点击某条记录的"编辑"按钮
2. 查看表单回填

**检查结果：**
- ⬜ 性别下拉框正确选中
- ⬜ 用工类型下拉框正确选中
- ⬜ 员工状态下拉框正确选中
- ⬜ 无"未选中"或显示数字的情况

---

### 8. 异常场景验证

**空值处理：**
- ⬜ 后端接收 null 值不报错
- ⬜ 数据库使用默认值
- ⬜ 前端显示"未知"或默认选项

**旧数据兼容：**
- ⬜ 迁移前的旧数据正常显示
- ⬜ 无中文值残留

---

## 📊 验收结果

**通过项数：** _____ / 30

**验收结论：**
- ⬜ **通过** - 所有检查项均通过，可以发布
- ⬜ **不通过** - 存在失败项，需要修复

**失败项说明：**
```
（如有失败项，请详细描述）




```

---

## 🔒 V3.0.5 冻结确认

**我已知晓并同意：**
- ⬜ V3.0.5 迁移文件已冻结，不得修改
- ⬜ 后续变更只能通过 V3.0.6+ 增量迁移
- ⬜ 修改已执行的迁移会导致 checksum mismatch

---

## 📝 备注

```
（其他需要说明的问题）




```

---

**验收人签字：** _______________  
**日期：** _______________  
**时间：** _______________
