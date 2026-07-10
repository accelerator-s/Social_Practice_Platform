# 社会实践平台 · 后端

这是社会实践平台的后端部分，为前端各应用（portal / unauth / admin / superadmin）提供接口、鉴权、数据持久化与业务处理。前端说明见 `../frontend`，接口路由约定见根目录 `../API.md`。

目前该目录仅有本说明，尚未落地代码。以下技术栈、目录结构、模块划分与代码要求是后端开发遵循的基线，新增代码需按此组织。

## 技术栈

- **Java 21**（LTS，使用记录类、密封类、模式匹配等现代语法）
- **Spring Boot 4.0.7**：Web、Validation、Security、Data JPA 等按需引入
- **Maven Wrapper 3.9.16**：仓库自带 `mvnw` / `mvnw.cmd`，无需本机预装 Maven
- **MySQL 8.4 LTS**：主数据库，字符集 `utf8mb4`

## 环境要求

- JDK 21（`java -version` 应为 21）
- MySQL 8.4，本地或容器均可
- 无需单独安装 Maven，构建统一走 Wrapper

## 构建与运行

```bash
./mvnw clean package        # 编译、测试、打包
./mvnw spring-boot:run      # 本地启动
java -jar target/*.jar      # 运行打好的 jar
./mvnw test                 # 只跑测试
```

数据库连接、端口等通过 `application.yml` 与环境变量配置，敏感信息（账号、密码、密钥）不写入仓库，用环境变量或本地未纳管的配置覆盖。本地把 `.env.example` 复制成 `.env` 再填即可，Spring 会自动加载。

`DB_USERNAME`、`DB_PASSWORD`、`APP_BOOTSTRAP_PASSWORD` 为必填项，没有内置默认值；开启邮件功能（`APP_EMAIL_SMTP_ENABLED=true`）时还需 `MAIL_HOST` / `MAIL_USERNAME` / `MAIL_PASSWORD`。这些项缺失时后端会在启动前直接报错拒绝启动，并列出待补的字段，避免带着空密码或半配的邮件功能上线。

首次启动时 Flyway 自动建表迁移；**数据库为空时会自动创建一个超级管理员**，账号固定为 `admin`（登录不加 `@sjtu.edu.cn` 后缀），初始密码取 `.env` 的 `APP_BOOTSTRAP_PASSWORD`，首次登录后请尽快修改。登录接口对不含 `@` 的输入：先按原样匹配系统账号（如 `admin`），匹配不到再补全 `@sjtu.edu.cn`，因此学生也可只填邮箱前缀登录。注册/找回密码走邮件验证码，默认关闭（`APP_EMAIL_SMTP_ENABLED=false`），需要时置 true 并按所用服务商填 `MAIL_HOST` / `MAIL_USERNAME` / `MAIL_PASSWORD`（端口默认 587 + STARTTLS，走 SSL 时另配 `MAIL_PORT` 等；发件人 From 固定取 `MAIL_USERNAME`）。

高德地图安全密钥存后端：设环境变量 `APP_AMAP_SECURITY_CODE`（可放 `backend/.env`）。前端 JSAPI 通过 `serviceHost` 把服务请求打到 `/api/amap/**`，由 `AmapProxyController` 追加该密钥再转发到高德，密钥不下发浏览器；该代理需登录访问。

## 目录结构

按业务域分模块（package-by-feature），每个模块内部一律分 controller / service / repository / domain / dto 五个文件夹——即使某层只有一个类也建对应文件夹，让所有模块结构一致；子业务多的模块在层内再按业务细分。`support` 是跨模块的基础设施，`user` 是被多个模块共用的账号实体。基础包名 `com.sjtu` 可按实际调整。

```
backend/
├─ mvnw, mvnw.cmd, .mvn/                # Maven Wrapper
├─ pom.xml                              # 依赖与构建配置
└─ src/
   ├─ main/
   │  ├─ java/com/sjtu/
   │  │  ├─ Application.java            # 启动入口，只做引导
   │  │  ├─ support/                    # 跨模块基础设施
   │  │  │  ├─ config/                  # Web、CORS、Jackson 配置
   │  │  │  ├─ security/                # 认证过滤器、cookie 令牌、当前用户、角色校验
   │  │  │  ├─ web/                     # 统一响应包装、分页
   │  │  │  ├─ exception/               # 全局异常处理、业务异常、错误码
   │  │  │  └─ common/                  # 工具、常量、枚举
   │  │  ├─ user/                       # 用户实体与仓库，被 auth/account/ops 共用
   │  │  ├─ auth/                       # 登录 / 注册 / 找回密码
   │  │  ├─ account/                    # 账户中心
   │  │  ├─ notification/               # 通知
   │  │  ├─ content/                    # 公开内容
   │  │  │  ├─ location/                # 地点 / 项目
   │  │  │  ├─ activity/                # 活动
   │  │  │  ├─ result/                  # 成果
   │  │  │  └─ registration/            # 报名
   │  │  ├─ workspace/                  # 我的项目工作台
   │  │  ├─ review/                     # 审核（admin）
   │  │  ├─ operation/                  # 运营（admin）：项目管理、地图配置
   │  │  └─ ops/                        # 运维（superadmin）
   │  └─ resources/
   │     ├─ application.yml             # 主配置
   │     └─ db/migration/               # 建表与迁移脚本
   └─ test/                             # 单元与集成测试
```

五个文件夹固定都建，某层只有一个类时也照建（以 content/location 为例）：

```
content/location/
├─ controller/
│  └─ LocationController.java          # 接口层，只收参转发
├─ service/
│  └─ LocationService.java             # 业务逻辑
├─ repository/
│  └─ LocationRepository.java          # 数据访问
├─ domain/
│  └─ Location.java                    # 实体
└─ dto/
   ├─ LocationSummaryResponse.java
   └─ LocationDetailResponse.java
```

流程复杂、子业务多的模块，在各层内再按具体业务拆（以 workspace 为例，含项目、成员、报名、成果、排期几条子业务）：

```
workspace/
├─ controller/
│  ├─ ProjectController.java           # 项目列表 / 详情 / 编辑
│  ├─ MemberController.java            # 成员增删
│  ├─ ApplicationController.java       # 报名审批
│  └─ OutcomeController.java           # 成果提交
├─ service/
│  ├─ ProjectService.java
│  ├─ MemberService.java
│  ├─ ApplicationService.java
│  └─ OutcomeService.java
├─ repository/
│  ├─ ProjectRepository.java
│  ├─ MemberRepository.java
│  ├─ ApplicationRepository.java
│  └─ OutcomeRepository.java
├─ domain/
│  ├─ Project.java
│  ├─ Member.java
│  ├─ Application.java
│  ├─ Outcome.java
│  └─ Schedule.java
└─ dto/
   ├─ project/                         # 子业务多时，dto 再按业务分子目录
   ├─ member/
   ├─ application/
   └─ outcome/
```

五层结构对大小模块都一样，只是层内类的多少不同。某层类较多时，可在该层文件夹里再开一层子业务子目录（如上面 dto 的 `project/`、`member/`），controller / service / repository 同理。

## 待开发的模块与组件

按业务域分模块，接口全部挂在 `/api` 前缀下，与前端各应用的静态路径前缀（`/`、`/admin/`、`/superadmin/`）分开。前端 `shared/data/api.js`、`account.js` 均已按 `/api/...` 请求，portal 的 vite dev proxy 已把 `/api` 转发到 `:8080`。实体字段以 `frontend/shared/data/schema.js` 和 `frontend/shared/data/seed/*.json` 为准，响应 DTO 与之对齐。

每个模块内部一律按 controller / service / repository / domain / dto 五个文件夹组织，下面列出的类分别落到对应层。路径已定，可直接作为前后端对接契约。

### 基础设施 support（先行，跨模块）

- **config**：`WebConfig`、`CorsConfig`、`JacksonConfig`。
- **security**：`SecurityConfig`、认证过滤器 `AuthTokenFilter`、令牌服务 `TokenService`、当前用户解析 `CurrentUserResolver`、角色校验注解与切面。登录态用同域 cookie（`path=/`，让 `/`、`/admin/`、`/superadmin/` 共享）；角色三级 `student` / `admin` / `superadmin`。
- **web**：统一响应 `ApiResponse`、分页 `PageResponse`、基础控制器。
- **exception**：`GlobalExceptionHandler`（`@RestControllerAdvice`）、业务异常 `BusinessException`、错误码枚举。
- **common**：工具类、常量、通用枚举。

### user（共用账号实体）

`User` 实体、`UserRepository`、`Role` 枚举。被 auth、account、ops 三个模块复用。

### 认证 auth（unauth，无鉴权）

组件：`AuthController`、`AuthService`、`TokenService`（在 support/security）。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，成功下发 cookie 令牌 |
| POST | `/api/auth/logout` | 登出，清除令牌 |
| POST | `/api/auth/register` | 注册 |
| POST | `/api/auth/email/verify` | 邮箱验证码校验 |
| POST | `/api/auth/password/reset-request` | 发送重置邮件 |
| POST | `/api/auth/password/reset` | 提交新密码 |

### 账户 account（portal，需登录）

组件：`AccountController`、`AccountService`。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/account/me` | 当前用户 |
| GET | `/api/account/stats` | 账户统计 |
| PUT | `/api/account/password` | 修改密码 |

### 通知 notification（portal，需登录）

组件：`NotificationController`、`NotificationService`、`NotificationRepository`、`Notification` 实体。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/notifications` | 通知列表 |
| GET | `/api/notifications/unread-count` | 未读数 |
| PATCH | `/api/notifications/{id}/read` | 标记单条已读 |
| POST | `/api/notifications/read-all` | 全部已读 |

### 首页地图 public map（portal，无鉴权）

首页地图只读取公开展示所需的地点锚点与活动热度/预览数据，不承载项目库详情、成果库详情或报名写入。当前后端入口已预留，内容模块落库前返回空列表。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/public/map/locations` | 首页地图地点锚点 |
| GET | `/api/public/map/activities` | 首页地图活动热度与 hover 预览 |

### 内容 content（portal，需登录）

子模块 location / activity / result / registration，各自内部再分 controller / service / repository / domain / dto。实体对齐 `schema.js` 的 `Location` / `Activity` / `Result`，`Location.province` 与 GeoJSON 省名一致。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/locations` | 地点列表 |
| GET | `/api/locations/{id}` | 地点详情 |
| GET | `/api/locations/{id}/activities` | 地点下活动 |
| GET | `/api/locations/{id}/results` | 地点下成果 |
| GET | `/api/activities` | 全站活动（地图热度汇总） |
| POST | `/api/activities/{id}/register` | 活动报名（需登录，写入 `Registration`） |
| GET | `/api/results` | 成果库列表 |
| GET | `/api/results/{id}` | 成果详情 |

### 工作台 workspace（portal，需登录）

组件：`WorkspaceProjectController`、`WorkspaceProjectService`、`WorkspaceProjectRepository`；`Project` 及子实体 `Member` / `Application` / `Outcome` / `Schedule`。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/workspace/projects` | 我的项目列表 |
| GET | `/api/workspace/projects/stats` | 工作台统计 |
| GET | `/api/workspace/projects/{id}` | 项目详情 |
| POST | `/api/workspace/projects` | 新建项目 |
| PUT | `/api/workspace/projects/{id}` | 四步编辑保存 |
| PATCH | `/api/workspace/projects/{id}/applications/{applicationId}` | 报名通过 / 拒绝 |
| POST | `/api/workspace/projects/{id}/members` | 添加成员 |
| DELETE | `/api/workspace/projects/{id}/members/{memberId}` | 移除成员 |
| POST | `/api/workspace/projects/{id}/outcomes` | 提交成果 |

### 审核 review（admin，角色 admin/superadmin）

组件：`ProjectReviewController`、`OutcomeReviewController`、`ReviewService`、`ReviewRepository`；`ProjectReview` / `OutcomeReview` / `ReviewRecord` 实体。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/admin/reviews/projects` | 项目待审列表 |
| GET | `/api/admin/reviews/projects/{id}` | 项目审核详情 |
| GET | `/api/admin/reviews/outcomes` | 成果待审列表 |
| GET | `/api/admin/reviews/outcomes/{id}` | 成果审核详情 |
| GET | `/api/admin/reviews/records` | 审核记录 |
| GET | `/api/admin/reviews/stats` | 审核首页统计 |
| POST | `/api/admin/reviews/decision` | 提交裁决（驳回须带意见） |

### 运营 operation（admin，角色 admin/superadmin）

组件：`ManagedProjectController`、`MapConfigController`、`OperationService`；`ManagedProject` / `MapProvince` 实体。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/admin/managed-projects` | 已上线项目 |
| PATCH | `/api/admin/managed-projects/{id}` | 上下架 |
| GET | `/api/admin/map-provinces` | 首页地图省份配置 |
| PATCH | `/api/admin/map-provinces/{province}` | 展示切换 |

### 运维 ops（superadmin，角色 superadmin）

组件：`OverviewController`、`UserAdminController`、`GovernanceController`、`MonitoringController`、`AlertController`、`AuditController`、`StatsController`、`OpsService`；`Alert` / `AuditLog` 实体，用户治理复用 `user` 模块。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/superadmin/overview` | 运维总览 |
| GET | `/api/superadmin/users` | 用户列表 |
| GET | `/api/superadmin/users/{id}` | 用户详情 |
| PATCH | `/api/superadmin/users/{id}` | 禁用 / 启用 |
| GET | `/api/superadmin/governance` | 行为异常检测 |
| POST | `/api/superadmin/governance/actions` | 治理处置 |
| GET | `/api/superadmin/monitoring` | 流量监控 |
| GET | `/api/superadmin/alerts` | 告警列表 |
| PATCH | `/api/superadmin/alerts/{id}` | 确认 / 静默 |
| GET | `/api/superadmin/audit` | 操作日志 |
| GET | `/api/superadmin/stats` | 运行统计 |

portal 地图侧的「项目」是 `Location`（按省份聚合的地点），workspace / review / operation 里的「项目」是含成员、成果、排期的完整实体，两者视角不同；落库时先理清是否同源，避免重复建模。

## 代码要求

沿用项目根 `.claude/CLAUDE.md` 的后端约定：

- 入口文件只负责启动服务、加载配置、注册中间件和挂载路由，不写业务逻辑。
- 路由（controller）层保持轻量，只做参数接收、鉴权/校验调用和响应转发。
- 业务逻辑放 service / use-case 层；数据访问放 repository / dao 层；校验、序列化、错误处理、工具函数各自拆到专门模块。
- controller、service、model、repository、config、公共工具按职责分离，不把完整流程堆在单个文件里。
- 单个源文件原则上不超过 750 行，接近上限先按职责拆分；生成产物（`target/` 等）不计入。
- 拆分或重构时保持接口路径、请求/响应格式、状态码、错误语义和持久化行为不变，除非需求明确要求调整。
- 注释用简洁自然的中文，只写「为什么」与非显而易见之处；不保留向后兼容垫片或旧命名别名，确认无用的代码直接删除。

## 与前端对接

- 前端数据层集中在 `frontend/shared/data/`，支持「本地 JSON / 后端 API」双模式：前端 `.env` 设 `VITE_USE_API=true` 即切到后端。
- 后端接口统一挂在 `/api` 前缀下，返回 JSON 的形状遵循 `frontend/shared/data/schema.js` 的定义，页面与 3D 引擎无需改动。前端 `api.js` 目前请求的是根路径（`/locations` 等），切后端时要同步改到 `/api/...`。
- 前端四个应用按路径前缀部署在同一域名（`/`、`/unauth/`、`/admin/`、`/superadmin/`），接口的 `/api` 前缀与它们并列，鉴权需与各应用角色要求对齐。
- 管理端角色分两层：普通管理员 `admin` 与超级管理员 `superadmin`。前端只做体验层门禁，真正的角色与权限校验必须在后端强制执行。
