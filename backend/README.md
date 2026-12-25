# 社会实践平台 · 后端

这是社会实践平台的后端部分，为前端各应用（portal / unauth / admin / superadmin）提供接口、鉴权、数据持久化与业务处理。前端说明见 `../frontend`，接口路由约定见根目录 `../API.md`。

已落地的业务闭环：注册登录与账户中心、项目（负责人编辑送审 → admin 审核上线 → 门户目录/首页地图展示 → 上下架与地图策展）、活动与报名（负责人建活动 → 学生报名 → 负责人审批，名额与重复报名有并发兜底）、成果（成员提交 → admin 审核 → 公开成果库，驳回可改后重投）、通知中心，以及 superadmin 运维台（运行概览、请求指标采集与流量监控、告警规则与处置、行为异常检测、审计日志、运行统计）。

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

`DB_USERNAME`、`DB_PASSWORD`、`APP_BOOTSTRAP_PASSWORD`、`MAIL_HOST`、`MAIL_USERNAME`、`MAIL_PASSWORD` 为必填项，没有内置默认值。这些项缺失时后端会在启动前直接报错拒绝启动，并列出待补的字段，避免带着空密码或半配的邮件功能上线。`APP_BOOTSTRAP_PASSWORD` 还要求至少 8 位且同时包含字母和数字，弱口令同样会被拒绝。

首次启动时 Flyway 自动建表迁移；**数据库为空时会自动创建一个超级管理员**，账号固定为 `admin`（登录不加 `@sjtu.edu.cn` 后缀），初始密码取 `.env` 的 `APP_BOOTSTRAP_PASSWORD`，首次登录后请尽快修改。登录接口对不含 `@` 的输入：先按原样匹配系统账号（如 `admin`），匹配不到再补全 `@sjtu.edu.cn`，因此学生也可只填邮箱前缀登录。注册/找回密码的验证码通过真实 SMTP 发信，按所用服务商填写 `MAIL_HOST` / `MAIL_PORT` / `MAIL_USERNAME` / `MAIL_PASSWORD`。加密方式按端口自动选择：465 使用直接 SSL，其他端口使用 STARTTLS；发件人 From 固定取 `MAIL_USERNAME`。

高德地图安全密钥存后端：设环境变量 `APP_AMAP_SECURITY_CODE`（可放 `backend/.env`）。前端 JSAPI 通过 `serviceHost` 把服务请求打到 `/_AMapService/**`（JSAPI 安全模式固定要求的一级路由），由 `AmapProxyController` 按子路径分流转发到高德（地图样式走 webapi、矢量瓦片走 fmap01、其余走 restapi）并追加该密钥，密钥不下发浏览器；该代理需登录访问。生产部署时 Nginx 需将 `/_AMapService` 前缀同样转发到后端。

## 目录结构

按业务域分模块（package-by-feature），每个模块内部按 controller / service / repository / domain / dto 分层；同一模块面向不同受众的接口拆成多个 controller（如 activity 模块下的公开目录、工作台管理、公共地图各一个）。`support` 是跨模块的基础设施，`user` 是被多个模块共用的账号实体。

```
backend/
├─ mvnw, mvnw.cmd, .mvn/                # Maven Wrapper
├─ pom.xml                              # 依赖与构建配置
└─ src/
   ├─ main/
   │  ├─ java/com/sjtu/
   │  │  ├─ Application.java            # 启动入口，只做引导
   │  │  ├─ support/                    # 跨模块基础设施
   │  │  │  ├─ config/                  # 启动配置校验、.env 加载
   │  │  │  ├─ security/                # SecurityConfig、cookie 会话过滤器、权限目录与校验
   │  │  │  ├─ web/                     # 统一 JSON 错误体
   │  │  │  ├─ exception/               # 全局异常处理、业务异常、错误码
   │  │  │  └─ email/                   # 验证码邮件发送
   │  │  ├─ user/                       # 用户实体与角色，被 auth/account/superadmin 共用
   │  │  ├─ auth/                       # 登录 / 注册 / 邮箱验证码 / 找回密码 / 会话与限流
   │  │  ├─ account/                    # 账户中心：资料、统计、改密码
   │  │  ├─ project/                    # 项目：公开目录、工作台编辑送审、admin 审核与运营
   │  │  ├─ activity/                   # 活动与报名：公开目录、报名、负责人管理与审批
   │  │  ├─ outcome/                    # 成果：提交、admin 审核、公开成果库、审核记录合并
   │  │  ├─ notification/               # 通知中心、已读状态与过期清理
   │  │  ├─ publicmap/                  # 首页 3D 地图公开数据
   │  │  ├─ amap/                       # 高德 JSAPI 服务端代理
   │  │  └─ superadmin/                 # 管理员账号管理
   │  └─ resources/
   │     ├─ application.yml             # 主配置（test profile 用 H2 内存库）
   │     └─ db/migration/               # Flyway 迁移 V1__auth_mvp … V25__remove_server_project_drafts
   └─ test/                             # 按模块划分的集成测试（RANDOM_PORT + HttpClient 真实走 HTTP）
```

## 模块与接口

接口全部挂在 `/api` 前缀下，与前端各应用的静态路径前缀（`/`、`/admin/`、`/superadmin/`）分开。响应字段对齐 `frontend/shared/data/schema.js`；所有 id 以字符串下发。鉴权用同域 HttpOnly cookie 会话（`path=/`，三个前缀共享），权限按角色的 permission key 校验（见 `support/security` 的 `PermissionCatalog`），错误统一返回 `{ error, message }`，message 为可直接展示的中文。

### 认证 auth（免登录）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，成功下发 cookie 会话 |
| POST | `/api/auth/logout` | 登出，清除会话 |
| POST | `/api/auth/register` | 注册（邮箱验证码，启动前须配置 SMTP） |
| POST | `/api/auth/email/verify` | 邮箱验证码校验 |
| POST | `/api/auth/password/reset-request` | 发送重置验证码 |
| POST | `/api/auth/password/reset` | 提交新密码 |

### 账户 account（需登录）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/account/me` | 当前用户 |
| GET | `/api/account/stats` | 账户统计 |
| PUT | `/api/account/password` | 修改密码 |
| PUT | `/api/account/profile` | 批量更新个人资料（手机/学院/年级/简介） |
| PATCH | `/api/account/profile/{field}` | 更新单项资料 |
| POST | `/api/account/setup` | 完善资料（multipart，可含头像） |
| POST | `/api/account/avatar` | 上传头像（multipart `file`，服务端校验并重编码为 PNG） |
| DELETE | `/api/account/avatar` | 移除头像 |

### 公开数据（免登录）

首页地图只读取公开展示所需的项目锚点与活动预览，不承载详情或写入。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/public/map/locations` | 首页地图项目锚点（已上线项目） |
| GET | `/api/public/map/activities` | 首页地图活动预览 |

### 门户目录（需登录，只读已发布项目）

目录端点只暴露「已通过审核且上架」的项目及其活动/成果；对未发布内容一律 404，不泄露存在性。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/locations` | 项目库列表 |
| GET | `/api/locations/{id}` | 项目详情 |
| GET | `/api/locations/{id}/activities` | 项目下活动 |
| GET | `/api/locations/{id}/results` | 项目下已通过成果 |
| GET | `/api/activities` | 全站可报名活动 |
| POST | `/api/activities/{id}/register` | 活动报名（重复报名 409，名额满 409，行锁防超卖） |
| GET | `/api/results` | 公开成果库 |
| GET | `/api/results/{id}` | 成果详情 |

### 工作台 workspace（需登录；项目管理仅负责人，成果提交负责人与成员均可）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/workspace/projects` | 我的项目列表（含成员、申请、成果） |
| GET | `/api/workspace/projects/stats` | 工作台统计 |
| GET | `/api/workspace/projects/{id}` | 项目详情 |
| POST | `/api/workspace/projects/submit` | 新建并送审（JSON 或 multipart；草稿在浏览器本地自动保存） |
| POST | `/api/workspace/projects/{id}/resubmit` | 修改被驳回项目并重新送审（JSON 或 multipart） |
| GET / POST | `/api/workspace/projects/{projectId}/activities` | 活动列表 / 新建活动 |
| PUT / DELETE | `/api/workspace/projects/{projectId}/activities/{activityId}` | 编辑 / 删除活动（已有报名不可删） |
| PATCH | `/api/workspace/projects/{projectId}/applications/{applicationId}` | 报名审批（approved / rejected） |
| POST | `/api/workspace/projects/{projectId}/outcomes` | 提交成果（进入待审） |
| POST | `/api/workspace/projects/{projectId}/outcomes/{outcomeId}/resubmit` | 被驳回成果重新送审 |

成果分类、批量提交、文字/文档/新闻链接及预览的接口与安全边界见 [成果内容说明](../docs/outcome-content.md)。

项目介绍正文（`content`）以 Markdown 原文字符串存取，后端不做 HTML 清洗，渲染与转义由前端 markdown-it（禁用原始 HTML）完成。头像、封面、正文插图与成果文件的图片上传共用一套安全管线：限字节读取、PNG/JPEG 魔数校验、限尺寸解码防解压炸弹、统一重编码、随机文件名原子落盘。随申报提交的正文插图按 IP（30 次/10 分钟）与用户（15 次/10 分钟）限流，配置见 `application.yml` 的 `app.account-action` 段。所有上传端点的异常拒绝（校验失败、超限、限流等）都会记入审计日志（action=`upload.rejected`），告警窗口内累计达到 `app.ops.upload-reject-threshold`（默认 10，环境变量 `APP_OPS_UPLOAD_REJECT_THRESHOLD`）时在运维告警中心触发 `upload-anomaly` 告警。

### 审核与运营 admin（角色 admin / superadmin）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/admin/projects/reviews` | 项目审核列表（全状态） |
| GET | `/api/admin/projects/reviews/{id}` | 项目审核详情 |
| POST | `/api/admin/projects/reviews/{id}/decision` | 项目裁决（驳回必填意见） |
| GET | `/api/admin/projects/review-stats` | 审核首页统计（项目 + 成果合并） |
| GET | `/api/admin/outcomes/reviews` | 成果审核列表（全状态） |
| GET | `/api/admin/outcomes/reviews/{id}` | 成果审核详情 |
| POST | `/api/admin/outcomes/reviews/{id}/decision` | 成果裁决（驳回必填意见） |
| GET | `/api/admin/reviews/records` | 审核记录（项目 + 成果合并倒序） |
| GET | `/api/admin/projects/managed` | 项目管理列表 |
| PUT | `/api/admin/projects/managed/{id}/status` | 上下架 |
| GET | `/api/admin/projects/published` | 首页地图可配置项目 |
| PUT | `/api/admin/projects/published/{id}/config` | 保存首页地图展示配置 |

### 管理员账号 superadmin（角色 superadmin）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET / POST | `/api/superadmin/admins` | 管理员列表 / 以 `{"userId":"123"}` 任命已验证且启用的学生为普通管理员 |
| DELETE | `/api/superadmin/admins/{userId}` | 撤销普通管理员权限，保留账号并恢复学生角色 |

### 运维台 superadmin（角色 superadmin）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/superadmin/overview` | 运维总览指标（在线数、请求量、告警、错误率等） |
| GET | `/api/superadmin/overview/trends` | 总览图表数据（请求与错误、每日访问、逐月新增用户、项目/成果审核状态分布；查询参数 `hours`=24/48/168、`days`=30/60/90、`months`=6/12，缺省 24/30/6，非法值返回 400 `INVALID_RANGE`） |
| GET | `/api/superadmin/users` | 用户列表（关键词 / 角色 / 状态筛选，分页） |
| GET | `/api/superadmin/users/{userId}` | 用户详情 |
| PUT | `/api/superadmin/users/{userId}/status` | 启用 / 禁用账号（禁用即终止会话） |
| GET | `/api/superadmin/governance` | 行为异常检测（异常用户与内容） |
| PUT | `/api/superadmin/governance/flags/{flagId}/dispose` | 将异常标记记为已处理，内容展示状态保持不变 |
| PUT | `/api/superadmin/governance/flags/{flagId}/allowlist`、`…/remove-allowlist` | 将用户加入或移出白名单 |
| PUT | `/api/superadmin/governance/flags/{flagId}/unlock-login`、`…/disable-user` | 解除登录锁定或禁用账号 |
| GET | `/api/superadmin/monitoring` | 流量监控（24 小时趋势 + 接口指标） |
| GET | `/api/superadmin/alerts` | 按 `status` 筛选后分页，响应体为数组，响应头 `X-Total-Count` 为筛选后的总数 |
| PUT | `/api/superadmin/alerts/{alertId}/status` | 告警确认 / 静默 |
| PUT | `/api/superadmin/alerts/{alertId}/unlock-login` | 解除登录锁定，锁定已失效时返回 409 |
| GET | `/api/superadmin/audit-logs` | 分页查询操作日志，可组合 `action`、`targetUserId` 和关键词 `query` 筛选 |
| GET | `/api/superadmin/stats` | 运行统计（累计规模 + 近 6 个月趋势） |

用户、告警和操作日志的分页参数 `page` 从 0 开始，`size` 范围为 1 至 100。账号禁用时撤销该用户的全部会话，重新启用后需要重新登录。

### 运维统计口径

- 日、月按上海时区划分。访问量按已落库的 API 请求次数统计，当前分钟写入后才计入。总览和运行统计使用同一口径。月新增用户、项目和成果均按首次创建时间统计，重复送审不会重复计数。
- 在线用户按近 15 分钟活跃的有效会话去重。活跃告警只统计 `firing`。总览错误率为近 15 分钟的 HTTP 5xx 请求占比。
- 流量监控按小时显示近 24 小时的请求数和 5xx 数。接口表取近 15 分钟请求量最高的 10 个接口，QPS 为请求量除以 900 秒，P95 取窗口内各分钟 P95 的最大值。

### 高德代理 amap（需登录）

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/_AMapService/**` | 转发前端 JSAPI 服务请求并追加安全密钥 |

门户目录里的「地点/项目」（`/api/locations`）与工作台、审核、运营里的「项目」同源于 `projects` 表，目录端点只是它面向门户的公开只读视图。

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

- 前端数据层集中在 `frontend/shared/data/`，全部数据走 `/api` 接口。
- 后端接口统一挂在 `/api` 前缀下，返回 JSON 的形状遵循 `frontend/shared/data/schema.js` 的定义。portal 的 vite dev proxy 已把 `/api` 转发到 `:8080`。
- 前端四个应用按路径前缀部署在同一域名（`/`、`/unauth/`、`/admin/`、`/superadmin/`），接口的 `/api` 前缀与它们并列，鉴权需与各应用角色要求对齐。
- 管理端角色分两层：普通管理员 `admin` 与超级管理员 `superadmin`。前端只做体验层门禁，真正的角色与权限校验必须在后端强制执行。
