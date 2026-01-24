你现在只处理数据库结构。

规则：
- 不修改 Java / 前端代码
- 所有 SQL 放入 backend/src/main/resources/db/
- 脚本必须可重复执行
- 使用 ALTER TABLE 或 IF EXISTS

输出：
- migration_xxx.sql
- 简要说明执行顺序