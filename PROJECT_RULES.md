# HRMS 项目工程规则（强制）

本文件用于约束 AI（Cursor）在 HRMS 项目中的所有代码生成与修改行为。  
本规则是工程级约束，优先级高于任何单次提示词。

---

## 一、项目基本信息

- 项目名称：HRMS Core（基础人力资源管理系统）  
- 项目类型：Web 系统（前后端分离）  
- 使用对象：内部管理系统  
- 当前阶段：核心基础版（Core）  

---

## 二、技术栈（严格固定）

### 后端

- Spring Boot  
- MyBatis Plus  
- MySQL  
- REST API 风格  

### 前端

- Vue 3  
- Vite  
- Element Plus  

### 技术边界说明

- 禁止替换或升级核心框架版本  
- 禁止为了“修复错误”而引入新技术栈  
- 如需调整技术选型，必须先提出方案并等待确认  

⚠️ 禁止引入未声明的框架或替换技术栈。

---

## 三、后端目录与模块规范（必须遵守）

### 1. 按业务模块分包

com.hrms.core 下仅允许存在以下一级业务模块：

- auth  
- department  
- position  
- employee  
- common  

不得新增其他一级模块，除非明确说明。

### 2. 模块内部结构

每个业务模块内只允许包含：

- controller  
- service  
- entity  
- mapper  

禁止跨模块直接调用 Mapper。

---

## 四、受保护文件（工程地基）

以下文件属于【工程地基】，Cursor 默认无权修改：

- backend/src/main/java/com/hrms/core/HrmsCoreApplication.java  
- backend/pom.xml  
- backend/src/main/resources/application.yml  
- frontend/vite.config.*  
- frontend/src/router/index.*  

规则：

- 若需要修改，必须先给出 diff  
- 必须说明修改原因  
- 必须等待人工确认  
- 禁止直接输出修改后的完整文件  

---

## 五、Mapper 扫描规则（高风险区）

后端启动类必须使用精确的 MapperScan 配置：

```java
@MapperScan({
  "com.hrms.core.auth.mapper",
  "com.hrms.core.department.mapper",
  "com.hrms.core.position.mapper",
  "com.hrms.core.employee.mapper"
})
```

严格禁止以下写法：

```java
@MapperScan("com.hrms.core")
```

任何扩大扫描范围的行为，均视为高风险修改，必须人工确认。

---

## 六、前端目录规范

### views 目录

views 必须按业务模块拆分：

- views/employee  
- views/department  
- views/position  

每个模块下：

- index.vue：列表页  
- edit.vue（如需要）  

---

## 七、开发原则（非常重要）

1. 不做过度设计  
2. 不提前实现未规划功能  
3. 所有代码必须“可读优先”  
4. 新增功能前，先确认模块归属  
5. 禁止一次生成大量复杂逻辑代码  

---

## 八、AI 使用约束（核心）

- 所有代码生成必须遵循“最小改动、最小影响”原则  
- 禁止跨模块修改代码  
- 禁止为消除某一模块报错而破坏已稳定模块  
- 禁止 AI 擅自假设数据库结构已同步  
- 如存在歧义或风险，必须先询问而不是直接生成  

---

## 九、数据库是一等公民

规则：

- 实体字段与数据库字段必须一一对应  
- 出现 Unknown column 错误，必须通过补字段解决  
- 禁止通过删除实体字段来迎合数据库  
- 每次实体字段变更，必须同步提供 SQL（ALTER 或 CREATE）  

---

## 十、数据库迁移规则（Flyway - 强制执行）

### 1. 迁移工具

- 项目使用 **Flyway** 进行数据库版本管理  
- 所有数据库结构变更必须通过迁移脚本完成  
- 严禁直接修改数据库结构  

### 2. 迁移文件命名（仅允许以下格式）

**✅ 标准格式：**

```
V{version}__{description}.sql
R__{description}.sql
```

**示例：**

- `V3_0_5__employee_status_to_int.sql`  
- `V3_0_6__add_salary_table.sql`  
- `R__views.sql`（可重复迁移）  

**❌ 禁止格式：**

- `migration_v*.sql`  
- `schema.sql`（初始化脚本应拆分为 V1 迁移）  
- 任何不符合 Flyway 标准的命名  

### 3. 版本号规则

- 版本号必须递增：V1 → V2 → V2_1 → V2_2 → V3_0_1 → V3_0_2  
- 已执行的迁移文件不能修改（checksum 校验）  
- 多人协作时必须协调版本号，避免冲突  

### 4. 迁移脚本要求

- 必须支持幂等性（可重复执行）  
- 使用 `IF NOT EXISTS` / `IF EXISTS` 条件判断  
- 添加清晰的注释说明功能和日期  
- 最后输出成功消息  

**模板：**

```sql
-- HRMS Core 数据库迁移脚本 V3.0.5 (2026-01-23)
-- 功能：添加 xxx 字段
-- 说明：本脚本可重复执行（幂等性）

USE hrms_db;

SET @dbname = DATABASE();
SET @tablename = 'sys_employee';
SET @columnname = 'new_field';

SET @preparedStatement = (SELECT IF(
    (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
     WHERE TABLE_SCHEMA = @dbname 
       AND TABLE_NAME = @tablename 
       AND COLUMN_NAME = @columnname) = 0,
    CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' VARCHAR(100) NULL'),
    'SELECT ''Column already exists'''
));

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

SELECT 'Migration V3.0.5 completed.' AS result;
```

### 5. AI 生成迁移脚本规则

- 生成迁移脚本时必须遵循 Flyway 命名规范  
- 必须检查现有最大版本号并递增  
- 必须包含幂等性检查  
- 必须输出文件路径：`backend/src/main/resources/db/migration/V{version}__{desc}.sql`  

### 6. 验收标准

- 启动后端应用，查看日志出现 `Successfully applied X migration`  
- 查询 `flyway_schema_history` 表确认迁移已记录  
- 验证数据库结构变更已生效  

### 7. 详细文档

完整迁移规范请参考：`backend/src/main/resources/db/MIGRATION_README.md`  

---

## 十一、Cursor 修改补充规则（V2.x 之后）

- 所有代码修改必须通过明确提示词执行  
- 提示词必须包含：修改范围 / 禁止事项 / 验收标准  
- 禁止任何“顺手重构”“结构优化”“代码美化”  
- 前端权限控制以 userRoleCode 为准，不允许推断  
- 后端权限规则优先级高于前端体验  

---

## 十二、变更说明

任何对本规则文件的修改，视为一次“系统级决策”。

---

## 十三、接口字段规则（SSOT - 单一事实源，强制）

### 13.1 目标

为避免接口字段越改越乱（如 deptId/departmentId 并存、前后端字段不一致、测试硬编码字段名），本项目强制使用 **SSOT（Single Source of Truth）**：接口字段规则只能在一个地方定义，其他地方只能引用。

### 13.2 强制规则（不可违背）

1) **接口字段必须白名单输出**  
- 后端对外返回（VO / JSON）必须执行“字段白名单”，只允许输出白名单字段。  
- 禁止直接返回 Entity 或 `BeanUtils.copyProperties` 后不做字段控制。  

2) **入参与出参分离**  
- 入参（Create/Update Request DTO）有自己的允许字段列表（写白名单）。  
- 出参（VO）有自己的允许字段列表（读白名单）。  
- 禁止“前端传什么后端就存什么”的透传模式。  

3) **字段收敛：同一语义只保留一个字段**  
- 例如部门字段：对外只允许 `deptId`（或你选定的命名），禁止再对外暴露 `departmentId`。  
- 若系统内部已有历史字段，必须通过“兼容期策略”逐步收敛（见 13.4）。  

4) **规则只允许在一个地方定义（SSOT）**  
- 每个业务模块必须存在一个 `*FieldContract`（字段契约）类，作为接口字段规则唯一事实源。  
- Controller/Service/Test/文档中禁止重复写死字段名集合（只能引用 Contract）。  

5) **测试必须基于 Contract 驱动**  
- 接口字段契约测试必须从 Contract 读取白名单与禁止字段，不允许硬编码字段名集合。  

### 13.3 落地要求（必须）

- employee 模块：`EmployeeFieldContract`  
- department 模块：`DepartmentFieldContract`  
- position 模块：`PositionFieldContract`  

至少包含：

- OUT_WHITELIST（出参白名单）  
- IN_WHITELIST（入参白名单）  
- FORBIDDEN_FIELDS（禁止字段，例如 departmentId、idCardNo 等历史/别名字段）  

### 13.4 兼容期策略（稳）

如历史上已存在重复字段（deptId/departmentId）：

- 后端：对外只输出一个（例如 deptId）  
- 后端：内部可识别旧字段（仅在入参转换层做兼容），但不得对外继续输出旧字段  
- Flyway：如涉及 DB 列名/语义一致性，必须走增量迁移，不得修改已执行迁移文件  

---

## 十四、Employee 接口字段规则（SSOT 实施，强制）

### 14.1 唯一事实源

- **文件位置**：`backend/src/main/java/com/hrms/core/employee/contract/EmployeeFieldContract.java`  
- **作用**：定义 Employee 接口所有字段的作用域（WRITE / READ_ONLY / FORBIDDEN）  
- **原则**：所有字段规则只在此处定义一次，Controller / Guard / Test / Doc 全部从此读取  

### 14.2 字段作用域定义

- **WRITE**：保存接口允许写入的字段（入参白名单）  
- **READ_ONLY**：只能出现在返回结果中的字段（输出字段，禁止写入）  
  - 派生字段：genderName、employmentTypeName、statusName、educationName、maritalStatusName、age  
  - 系统字段：createTime、updateTime  
- **FORBIDDEN**：任何情况下都不允许使用的字段（永久禁止）  
  - **departmentId**：永久禁止，已收敛为 deptId  
  - **idCardNo**：永久禁止，已收敛为 idCard  
  - 下划线风格字段：dept_id、employment_type、hire_date 等  

### 14.3 核心规则（永久禁止违反）

1. **deptId 是唯一允许的部门字段**  
   - ✅ 允许：deptId（入参和出参）  
   - ❌ 禁止：departmentId（任何场景）  
   - ❌ 禁止：dept_id（下划线风格）  

2. **idCard 是唯一允许的身份证字段**  
   - ✅ 允许：idCard（入参和出参）  
   - ❌ 禁止：idCardNo（任何场景）  
   - ❌ 禁止：id_card（下划线风格）  

3. **禁止同时输出同义字段**  
   - 接口返回 JSON 中不得同时出现 deptId 和 departmentId  
   - 接口返回 JSON 中不得同时出现 idCard 和 idCardNo  

4. **禁止在 Controller/Test/Doc 中复制字段列表**  
   - 所有字段集合必须从 EmployeeFieldContract 读取  
   - 禁止硬编码 `Set.of("deptId", "name", ...)`  

### 14.4 变更流程（必须按顺序执行）

1. **修改 EmployeeFieldContract.java**  
   - 新增/删除/修改字段定义  
   - 设置正确的 FieldScope（WRITE / READ_ONLY / FORBIDDEN）  

2. **修改 DTO/VO**  
   - EmployeeSaveRequest：入参 DTO  
   - EmployeeVO：出参 VO  

3. **修改 Service 映射**  
   - EmployeeServiceImpl.convertToVO()：确保只映射白名单字段  

4. **运行契约测试**  
   - `mvn test -Dtest=EmployeeApiContractTest`  
   - 测试会自动从 Contract 读取规则并验证  

5. **更新文档**  
   - docs/EMPLOYEE_FIELD_CONTRACT.md  

### 14.5 验收标准

- ✅ `mvn clean compile` 编译通过  
- ✅ `mvn test -Dtest=EmployeeApiContractTest` 全部通过  
- ✅ `/employee/list` 响应不包含 departmentId，只包含 deptId  
- ✅ `POST /employee` 提交 departmentId 返回 code=400 且 message 包含字段名  
- ✅ `POST /employee` 提交 idCardNo 返回 code=400 且 message 包含字段名  
- ✅ `POST /employee` 提交 createTime / genderName 等只读字段返回 code=400  

### 14.6 禁止事项（严格）

- ❌ 禁止在 EmployeeVO 中添加 departmentId 字段  
- ❌ 禁止在 EmployeeController 中硬编码字段名集合  
- ❌ 禁止在 EmployeeApiContractTest 中硬编码白名单/黑名单  
- ❌ 禁止绕过 EmployeeFieldContract 直接修改字段规则  
- ❌ 禁止为了"兼容旧前端"而继续输出 departmentId  

### 14.7 Cursor AI 执行规则

当收到涉及 Employee 接口字段的需求时：

1. **必须先检查** EmployeeFieldContract 是否存在  
2. **必须先读取** EmployeeFieldContract 的当前规则  
3. **必须先确认** 字段变更是否违反 SSOT 原则  
4. **必须先提示** 如果发现字段重复/别名泄漏  
5. **必须按顺序** 执行变更流程（Contract → DTO/VO → Service → Test → Doc）  

---

以上为 HRMS 项目所有强制工程规则，所有参与开发的人员和 AI 均必须严格遵守。
