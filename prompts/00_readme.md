# HRMS Prompts 使用说明

本目录下的 prompts 是 HRMS 项目的【操作指令模板】。
它们不是规范文档，而是用于约束 Cursor 行为的“可执行指令”。

使用原则：
- 每次让 Cursor 开始新任务前，先选择一个最匹配的 prompt
- 一个任务只使用一个 prompt
- 不允许混用或自由发挥

所有 prompts 均受 PROJECT_RULES.md 约束。

你正在 HRMS 项目中执行【模块级 CRUD 开发任务】。

【当前模块】
<模块名>

【允许的修改范围】
- 仅限 <模块名> 模块目录
- Controller / Service / ServiceImpl / Mapper / Entity
- 对应前端 views/<模块名>/ 下页面
- 对应前端 api/<模块名>.js

【严格禁止】
- 修改 HrmsCoreApplication.java
- 修改 pom.xml、application.yml
- 修改其他业务模块
- 引入新依赖或新技术栈
- 为未开发模块“顺手修 Bug”

【开发要求】
- 使用 MyBatis-Plus
- REST 风格接口
- 返回统一 Result 结构
- 不做超出 CRUD 的业务逻辑

【完成标准】
- 列表 / 新增 / 编辑 / 删除 均可正常调用
- 不影响任何其他模块
- 后端日志无新增 ERROR

如果需求不清楚，必须先提问，不得假设。

你正在执行【问题修复任务】。

【修复原则】
- 只修复当前明确报错的问题
- 修改范围越小越好
- 不进行结构重构
- 不进行代码优化
- 不顺手修复“看起来不太好”的代码

【禁止行为】
- 修改受保护文件
- 扩大 MapperScan 范围
- 为了消除报错而破坏已稳定模块

【输出要求】
- 明确指出修改了哪些文件
- 每个文件说明“为什么必须改”
- 不输出无关说明

你正在执行【数据库结构调整任务】。

【核心原则】
- 数据库是一等公民
- 实体字段变化必须通过 SQL 同步
- 不允许通过删除实体字段来迎合数据库

【允许的操作】
- 在 backend/src/main/resources/db/ 下新增 migration_xxx.sql
- 使用 ALTER TABLE / CREATE TABLE IF NOT EXISTS
- 每条 SQL 必须有用途注释

【禁止的操作】
- 修改任何 Java 代码
- 修改前端代码
- 假设数据库结构已存在

【输出要求】
- 只输出 SQL 文件内容
- 简要说明执行顺序