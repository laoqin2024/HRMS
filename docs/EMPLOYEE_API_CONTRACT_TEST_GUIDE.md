# Employee API 契约测试运行指南

## 🚀 快速开始

### 方法 1：命令行运行（推荐）

```bash
# 进入后端目录
cd backend

# 运行单个测试类
mvn test -Dtest=EmployeeApiContractTest

# 运行所有测试
mvn test

# 跳过测试（如果只想编译）
mvn clean install -DskipTests
```

---

## 💻 IDE 运行配置

### IntelliJ IDEA 配置

#### 方法 1：直接运行测试类

1. **打开测试文件**
   - 导航到 `backend/src/test/java/com/hrms/core/employee/EmployeeApiContractTest.java`

2. **运行整个测试类**
   - 点击类名左侧的绿色运行按钮 ▶️
   - 或右键点击类名 → `Run 'EmployeeApiContractTest'`

3. **运行单个测试方法**
   - 点击测试方法左侧的绿色运行按钮 ▶️
   - 或右键点击方法名 → `Run 'testEmployeeListShouldMatchWhitelist()'`

#### 方法 2：配置 Maven 运行配置

1. **打开 Run/Debug Configurations**
   - 菜单栏：`Run` → `Edit Configurations...`

2. **添加 Maven 配置**
   - 点击左上角 `+` → 选择 `Maven`
   - Name: `Employee API Contract Test`
   - Working directory: `$PROJECT_DIR$/backend`
   - Command line: `test -Dtest=EmployeeApiContractTest`
   - 点击 `OK`

3. **运行配置**
   - 在工具栏选择 `Employee API Contract Test`
   - 点击运行按钮 ▶️

#### 方法 3：使用 Maven 工具窗口

1. **打开 Maven 工具窗口**
   - 菜单栏：`View` → `Tool Windows` → `Maven`
   - 或点击右侧边栏的 `Maven` 标签

2. **展开项目结构**
   - 展开 `hrms-core` → `Lifecycle`

3. **运行测试**
   - 双击 `test` 运行所有测试
   - 或右键 `test` → `Run Maven Build`

---

### VS Code 配置

#### 方法 1：使用 Java Test Runner

1. **安装扩展**
   - 安装 `Java Extension Pack`（包含 Test Runner）

2. **运行测试**
   - 打开测试文件
   - 点击测试方法上方的 `Run Test` 按钮
   - 或在测试资源管理器中运行

#### 方法 2：使用终端

1. **打开集成终端**
   - 快捷键：`` Ctrl + ` ``

2. **运行测试**
   ```bash
   cd backend
   mvn test -Dtest=EmployeeApiContractTest
   ```

---

## 🔧 常见问题排查

### 问题 1：找不到测试类

**症状**：IDE 无法识别测试类，没有运行按钮

**解决方案**：

1. **刷新 Maven 项目**
   - IntelliJ IDEA: 右键 `pom.xml` → `Maven` → `Reload Project`
   - VS Code: 命令面板 → `Java: Clean Java Language Server Workspace`

2. **标记测试目录**
   - IntelliJ IDEA: 右键 `src/test/java` → `Mark Directory as` → `Test Sources Root`

3. **重新导入项目**
   - IntelliJ IDEA: `File` → `Invalidate Caches / Restart...`

---

### 问题 2：依赖未下载

**症状**：提示找不到 `@Test`、`MockMvc` 等类

**解决方案**：

1. **下载 Maven 依赖**
   ```bash
   cd backend
   mvn clean install
   ```

2. **在 IDE 中下载依赖**
   - IntelliJ IDEA: Maven 工具窗口 → 点击刷新按钮 🔄
   - VS Code: 命令面板 → `Java: Force Java Compilation`

3. **检查网络连接**
   - 确保可以访问 Maven 中央仓库
   - 或配置国内镜像（阿里云）

---

### 问题 3：测试运行失败

**症状**：测试启动失败，提示数据库连接错误

**解决方案**：

1. **检查数据库配置**
   - 确保 MySQL 服务已启动
   - 检查 `backend/src/main/resources/application.yml` 中的数据库配置

2. **检查数据库连接**
   ```bash
   mysql -u root -p
   # 输入密码后
   SHOW DATABASES;
   USE hrms_db;
   ```

3. **运行 Flyway 迁移**
   ```bash
   cd backend
   mvn flyway:migrate
   ```

---

### 问题 4：测试数据问题

**症状**：测试提示"数据库中没有员工记录"

**解决方案**：

测试会自动创建测试数据，无需手动准备。如果仍然失败：

1. **检查日志输出**
   - 查看是否有 "⚠️ 数据库中没有员工记录，自动创建测试员工..."
   - 查看是否有 "✅ 测试员工创建成功，ID: X"

2. **手动创建测试数据**（可选）
   ```sql
   INSERT INTO sys_employee (
       employee_no, name, gender, dept_id, position_id, 
       hire_date, employment_type, status, 
       create_time, update_time
   ) VALUES (
       'TEST001', '测试员工', 1, 1, 1, 
       '2024-01-01', 1, 1, 
       NOW(), NOW()
   );
   ```

---

## 📊 测试输出解读

### 成功输出示例

```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.hrms.core.employee.EmployeeApiContractTest
✅ 数据库中已有 5 条员工记录
✅ 字段白名单验证通过：/employee/list 返回 47 个字段，全部符合白名单
✅ 测试 1 通过：/api/employee/list 返回的字段符合白名单
✅ 字段白名单验证通过：/employee/1 返回 47 个字段，全部符合白名单
✅ 测试 2 通过：/api/employee/{id} 返回的字段符合白名单
✅ 测试 3 通过：禁止字段（departmentId、idCardNo）不存在
✅ 测试 4 通过：枚举字段（gender、employmentType、status 等）为数字类型
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.345 s
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

### 失败输出示例

```
[ERROR] Tests run: 4, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 2.123 s <<< FAILURE!
[ERROR] testForbiddenFieldsShouldNotExist  Time elapsed: 0.234 s  <<< FAILURE!
org.opentest4j.AssertionFailedError: 
❌ 测试失败：接口返回包含禁止字段 'departmentId'
请检查 EmployeeVO 是否重新添加了该字段。
详见文档：docs/API_FIELD_WHITELIST_RULES.md

Expected: false
Actual: true
```

---

## 🎯 快速验证

### 一键验证脚本

创建文件 `backend/run-contract-test.sh`：

```bash
#!/bin/bash

echo "🚀 开始运行 Employee API 契约测试..."
echo ""

cd "$(dirname "$0")"

# 检查 Maven 是否安装
if ! command -v mvn &> /dev/null; then
    echo "❌ 错误：未找到 Maven，请先安装 Maven"
    exit 1
fi

# 检查数据库连接
echo "📊 检查数据库连接..."
mysql -u root -p"Apollo@487511" -e "USE hrms_db; SELECT 1;" &> /dev/null
if [ $? -ne 0 ]; then
    echo "❌ 错误：无法连接到数据库，请检查 MySQL 服务是否启动"
    exit 1
fi
echo "✅ 数据库连接正常"
echo ""

# 运行测试
echo "🧪 运行契约测试..."
mvn test -Dtest=EmployeeApiContractTest

# 检查测试结果
if [ $? -eq 0 ]; then
    echo ""
    echo "✅ 测试全部通过！"
else
    echo ""
    echo "❌ 测试失败，请查看上方日志"
    exit 1
fi
```

**使用方法**：

```bash
# 添加执行权限
chmod +x backend/run-contract-test.sh

# 运行测试
./backend/run-contract-test.sh
```

---

## 📚 相关文档

- [Employee API 契约测试实施总结](./EMPLOYEE_API_CONTRACT_TEST.md)
- [API 字段白名单规则](./API_FIELD_WHITELIST_RULES.md)
- [开发人工卡点 Checklist](./DEV_CHECKLIST.md)

---

## 💡 最佳实践

### 开发流程

1. **修改代码前**
   ```bash
   # 运行测试，确保当前状态正常
   mvn test -Dtest=EmployeeApiContractTest
   ```

2. **修改代码**
   - 修改 EmployeeVO
   - 修改 Service 映射
   - 修改测试白名单（如果需要）

3. **修改代码后**
   ```bash
   # 再次运行测试，确保修改没有破坏契约
   mvn test -Dtest=EmployeeApiContractTest
   ```

4. **提交代码**
   ```bash
   git add .
   git commit -m "feat: 新增 xxx 字段"
   git push
   ```

### CI/CD 集成

在 `.github/workflows/test.yml` 或 Jenkins Pipeline 中添加：

```yaml
- name: Run Contract Tests
  run: |
    cd backend
    mvn test -Dtest=EmployeeApiContractTest
```

---

**最后更新**：2026-01-23  
**维护团队**：HRMS 开发组
