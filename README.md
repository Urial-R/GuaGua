# 图书馆座位预约系统

基于 Spring Boot + Vue 3 的图书馆座位预约管理系统，支持座位地图可视化、预约签到、违规管理、数据统计等功能。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 3.2.0 |
| ORM | MyBatis-Plus | 3.5.5 |
| 数据库 | MySQL | 8.0+ |
| 缓存 | Redis | 6.0+ |
| 认证 | JWT (jjwt) | 0.12.3 |
| 密码加密 | BCrypt (Spring Security Crypto) | — |
| Excel | EasyExcel | 3.3.2 |
| 前端框架 | Vue 3 | 3.4.21 |
| 构建工具 | Vite | 5.x |
| UI 框架 | Element Plus | 2.5.6 |
| 图表 | ECharts | 5.5.0 |
| 状态管理 | Pinia | 2.1.7 |
| 路由 | Vue Router | 4.3.0 |
| HTTP | Axios | 1.6.7 |

## 功能概览

**学生端**
- 座位地图可视化：按楼层/区域切换，CSS Grid 网格渲染，设施筛选（电源/台灯/靠窗），悬停 Tooltip
- 预约座位：时间段选择 + 10 步校验链 + 幂等防重
- 我的预约：签到 / 取消 / 续座
- 收藏座位、消息中心、举报、换座申请、违规记录
- 查看公告、提交反馈

**管理员端**
- 区域与座位 CRUD + 批量状态管理
- 预约全量查看、举报审核（联动扣分）、换座审核（二次校验）
- 违规管理 + 排名统计
- 学生管理：列表、封禁/解封、信用分调整、批量导入
- 公告管理：发布 / 编辑 / 置顶 / 归档
- 反馈管理：查看 / 回复
- 数据统计大屏（ECharts）+ Excel 导出
- 操作日志审计、系统配置

**定时任务**（Redis 分布式锁）
- 超时未签到自动释放 + 扣分
- 预约到期自动完成
- 研讨室最低人数检测
- 信用分周期恢复

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.6+
- MySQL 8.0+
- Redis 6.0+
- Node.js 18+

### 1. 初始化数据库

```sql
-- 执行建库建表脚本
source backend/sql/init.sql;

-- 执行种子数据（管理员 + 测试学生 + ~900 座位）
source backend/sql/seed.sql;
```

### 2. 配置后端

编辑 `backend/src/main/resources/application.yml`，修改数据库和 Redis 连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/library_seat?...
    username: root
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379
```

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
# 服务运行在 http://localhost:8080
```

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
# 服务运行在 http://localhost:3000，自动代理 /api 到 8080
```

### 5. 访问系统

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 超级管理员 | `admin` | `admin123` |
| 普通馆管员 | `librarian` | `admin123` |
| 测试学生 | `2024000001` ~ `2024000050` | `123456` |

## 项目结构

```
library_demo/
├── backend/
│   ├── sql/
│   │   ├── init.sql              # 建库建表（15 张表）
│   │   └── seed.sql              # 种子数据
│   ├── src/main/java/com/library/
│   │   ├── annotation/           # @AutoLog, @RequireRole
│   │   ├── aspect/               # AOP 日志切面
│   │   ├── common/               # Result, PageResult, 全局异常
│   │   ├── config/               # MyBatis-Plus, Redis, WebMvc 配置
│   │   ├── controller/           # 14 个 Controller
│   │   ├── entity/               # 15 个实体类
│   │   ├── interceptor/          # JWT 拦截器, 限流拦截器
│   │   ├── mapper/               # MyBatis-Plus Mapper
│   │   ├── service/              # 业务接口 + 实现
│   │   ├── task/                 # 定时任务
│   │   ├── util/                 # JWT, BCrypt 工具
│   │   └── LibraryApplication.java
│   ├── src/main/resources/
│   │   └── application.yml       # 应用配置
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── api/index.js          # Axios 封装 + 拦截器
│   │   ├── router/index.js       # 路由 + 导航守卫
│   │   ├── stores/user.js        # Pinia 用户状态
│   │   ├── views/
│   │   │   ├── layout/           # AdminLayout, StudentLayout
│   │   │   ├── admin/            # 12 个管理员页面
│   │   │   ├── student/          # 9 个学生页面
│   │   │   └── Login.vue
│   │   ├── App.vue
│   │   ├── main.js
│   │   └── style.css
│   ├── index.html
│   ├── vite.config.js
│   └── package.json
├── 文档.md                       # 系统文档（功能图 + ER 图）
├── 计划.md                       # 实施计划
└── README.md
```

## API 概览

| 模块 | 端点 | 说明 |
|------|------|------|
| 鉴权 | `/api/auth/**` | 管理员/学生登录、学生注册 |
| 区域 | `/api/zones` | CRUD + 状态切换 |
| 座位 | `/api/seats/**` | 按区查询、座位地图、时间线、批量状态 |
| 预约 | `/api/reservations` | 创建(幂等)、签到、取消、续座 |
| 举报 | `/api/reports` | 提交(幂等)、审核(联动扣分) |
| 换座 | `/api/exchanges` | 申请(幂等)、审核(二次校验) |
| 违规 | `/api/violations` | 个人/全量查询、排名统计 |
| 收藏 | `/api/favorites` | 增删查 |
| 消息 | `/api/messages` | 列表、已读、一键已读、未读数 |
| 公告 | `/api/announcements/**` | 增删改查、置顶 |
| 反馈 | `/api/feedback/**` | 提交、查看、回复 |
| 统计 | `/api/stats/**` | 概览、时段占用、日趋势、区域排名、Excel 导出 |
| 管理 | `/api/admin/**` | 配置管理、日志审计、管理员增删、学生导入/封禁/调分 |

## 数据库设计

15 张表：`admin`、`student`、`zone`、`seat`、`reservation`、`reservation_member`、`violation`、`message`、`report`、`seat_exchange`、`favorite`、`operation_log`、`system_config`、`announcement`、`feedback`。

详细 ER 图在文件夹里面。

## License

MIT
