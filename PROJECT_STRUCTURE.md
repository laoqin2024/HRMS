# HRMS Core 项目结构说明

## 项目概述

基础人力资源管理系统（HRMS Core），采用前后端分离架构。

## 技术栈

- **前端**: Vue 3 + Vite + Element Plus
- **后端**: Spring Boot + MyBatis Plus
- **数据库**: MySQL
- **接口风格**: REST API

## 后端项目结构（按业务模块分层）

```
backend/
├── pom.xml                                    # Maven配置文件
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/hrms/core/
│   │   │       ├── HrmsCoreApplication.java   # Spring Boot启动类
│   │   │       ├── common/                    # 通用组件
│   │   │       │   └── Result.java            # 统一响应结果封装
│   │   │       ├── auth/                      # 认证与用户模块
│   │   │       │   ├── controller/
│   │   │       │   │   ├── AuthController.java   # 认证控制器
│   │   │       │   │   └── UserController.java   # 用户控制器
│   │   │       │   ├── entity/
│   │   │       │   │   └── User.java             # 用户实体
│   │   │       │   ├── mapper/
│   │   │       │   │   └── UserMapper.java      # 用户Mapper
│   │   │       │   ├── service/
│   │   │       │   │   └── UserService.java      # 用户服务接口
│   │   │       │   └── service/impl/
│   │   │       │       └── UserServiceImpl.java  # 用户服务实现
│   │   │       ├── department/                # 部门模块
│   │   │       │   ├── controller/
│   │   │       │   │   └── DepartmentController.java
│   │   │       │   ├── entity/
│   │   │       │   │   └── Department.java
│   │   │       │   ├── mapper/
│   │   │       │   │   └── DepartmentMapper.java
│   │   │       │   ├── service/
│   │   │       │   │   └── DepartmentService.java
│   │   │       │   └── service/impl/
│   │   │       │       └── DepartmentServiceImpl.java
│   │   │       ├── position/                  # 岗位模块
│   │   │       │   ├── controller/
│   │   │       │   │   └── PositionController.java
│   │   │       │   ├── entity/
│   │   │       │   │   └── Position.java
│   │   │       │   ├── mapper/
│   │   │       │   │   └── PositionMapper.java
│   │   │       │   ├── service/
│   │   │       │   │   └── PositionService.java
│   │   │       │   └── service/impl/
│   │   │       │       └── PositionServiceImpl.java
│   │   │       └── employee/                  # 员工模块
│   │   │           ├── controller/
│   │   │           │   └── EmployeeController.java
│   │   │           ├── entity/
│   │   │           │   └── Employee.java
│   │   │           ├── mapper/
│   │   │           │   └── EmployeeMapper.java
│   │   │           ├── service/
│   │   │           │   └── EmployeeService.java
│   │   │           └── service/impl/
│   │   │               └── EmployeeServiceImpl.java
│   │   └── resources/
│   │       └── application.yml                 # Spring Boot配置文件
└── .gitignore
```

### 后端模块说明

1. **用户与登录模块** (`User`, `AuthController`)
   - 用户管理：CRUD操作
   - 登录认证：登录/登出接口（待实现）

2. **部门管理模块** (`Department`)
   - 部门CRUD操作
   - 支持树形结构（parentId字段）

3. **岗位管理模块** (`Position`)
   - 岗位CRUD操作
   - 关联部门（deptId字段）

4. **员工管理模块** (`Employee`)
   - 员工CRUD操作
   - 关联部门和岗位

## 前端项目结构

```
frontend/
├── package.json                               # 依赖配置
├── vite.config.js                            # Vite配置文件
├── index.html                                 # HTML入口文件
├── src/
│   ├── main.js                               # Vue应用入口
│   ├── App.vue                               # 根组件
│   ├── router/
│   │   └── index.js                          # 路由配置
│   ├── layout/
│   │   └── index.vue                         # 布局组件
│   ├── views/                                # 页面组件
│   │   ├── auth/
│   │   │   └── Login.vue                     # 登录页面
│   │   ├── dashboard/
│   │   │   └── index.vue                     # 首页
│   │   ├── user/
│   │   │   └── index.vue                     # 用户管理页面
│   │   ├── department/
│   │   │   └── index.vue                     # 部门管理页面
│   │   ├── position/
│   │   │   └── index.vue                     # 岗位管理页面
│   │   └── employee/
│   │       └── index.vue                     # 员工管理页面
│   ├── api/                                  # API接口
│   │   ├── auth.js                           # 认证接口
│   │   ├── user.js                           # 用户接口
│   │   ├── department.js                     # 部门接口
│   │   ├── position.js                       # 岗位接口
│   │   └── employee.js                       # 员工接口
│   └── utils/
│       └── request.js                         # Axios请求封装
└── .gitignore
```

### 前端模块说明

1. **路由配置** (`router/index.js`)
   - 登录页：`/login`
   - 主布局：`/` (包含侧边栏和内容区)
   - 各功能模块路由

2. **布局组件** (`layout/index.vue`)
   - 侧边栏导航菜单
   - 顶部Header
   - 主内容区

3. **页面组件** (`views/`)
   - 各模块的列表页面（包含表格、分页、增删改查按钮）
   - 登录页面

4. **API接口** (`api/`)
   - 统一的REST API调用封装
   - 每个模块对应一个API文件

## 数据库设计

### 表结构（需要手动创建）

1. **sys_user** - 用户表
2. **sys_department** - 部门表
3. **sys_position** - 岗位表
4. **sys_employee** - 员工表

## 启动说明

### 数据库初始化

**执行顺序（重要）：**

1. **执行 schema.sql**（首次初始化）
   ```bash
   mysql -u root -p < backend/src/main/resources/db/schema.sql
   ```

2. **执行 migration_v1_20260116.sql**（补齐字段）
   ```bash
   mysql -u root -p < backend/src/main/resources/db/migration_v1_20260116.sql
   ```
   
   注意：migration 脚本可重复执行，字段已存在则自动跳过。

详细说明请参考：`backend/src/main/resources/db/README.md`

### 后端启动

1. 修改 `application.yml` 中的数据库连接信息
2. 运行 `HrmsCoreApplication.java`

### 前端启动

1. 进入 `frontend` 目录
2. 执行 `npm install` 安装依赖
3. 执行 `npm run dev` 启动开发服务器
4. 访问 `http://localhost:3000`

## 接口说明

### 基础路径
- 后端：`http://localhost:8080/api`
- 前端代理：`/api` -> `http://localhost:8080`

### REST API规范

- GET `/module/list` - 列表查询（支持分页）
- GET `/module/{id}` - 根据ID查询
- POST `/module` - 新增
- PUT `/module` - 更新
- DELETE `/module/{id}` - 删除

### 统一响应格式

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {}
}
```

## 注意事项

1. 本项目仅为骨架代码，具体业务逻辑需要后续实现
2. 登录认证功能需要完善（JWT、Session等）
3. 数据库表结构需要根据实体类创建
4. 前端页面中的新增/编辑功能需要实现弹窗表单
5. 需要添加数据校验和异常处理
