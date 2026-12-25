# API 路由文档

路由名唯一来源是 `frontend/shared/router/route-names.js` 的 `ROUTE` 常量，命名为 `命名空间.资源.动作`。

URL 结构统一为 **`{应用部署前缀}/:locale/{页面路径}`**：语言段 `:locale` 永远紧跟在各应用自己的 base 之后。portal 的 base 是 `/`，所以语言段是整条 URL 的首段（`/:locale/...`）；unauth、admin、superadmin 的 base 分别是 `/unauth/`、`/admin/`、`/superadmin/`，语言段排在该前缀之后（`/unauth/:locale/...`、`/admin/:locale/...`、`/superadmin/:locale/...`）。

管理端分两层：普通管理员在 admin 应用（业务侧：审核、项目管理、地图配置），超级管理员额外可进独立的 superadmin 运维控制台（用户治理、监控告警、审计统计）。admin 路由要求角色 `admin` 或 `superadmin`，superadmin 路由要求角色 `superadmin`；角色门禁只做前端体验层，真正强制在后端。

`:locale` 取值为 ASCII（当前 `zh` / `en`，默认 `zh`），由 `guards.js` 校验，非法值（如 `fr`）在同名路由内被改写为默认语言。下表路径中的 `:locale` 代入 `zh` 或 `en` 即为实际地址（如 `/zh/projects`、`/en/projects`、`/admin/en/records`）。重定向与跨应用跳转都跟随用户当前/记住的语言，不写死 `zh`。

## 应用入口

| 应用 | 构建目录 | 生产路径前缀 | 本地开发地址 |
| --- | --- | --- | --- |
| portal | `frontend/dist/portal` | `/` | `http://localhost:5173` |
| unauth | `frontend/dist/unauth` | `/unauth/` | `http://localhost:5174` |
| admin | `frontend/dist/admin` | `/admin/` | `http://localhost:5175` |
| superadmin | `frontend/dist/superadmin` | `/superadmin/` | `http://localhost:5176` |

## Portal

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/` | - | 重定向到 `/:locale`（偏好语言，localStorage 记住的选择，默认 `zh`） |
| GET | `/:locale` | `portal.home` | 首页 |
| GET | `/:locale/projects` | `portal.projects.list` | 项目库 |
| GET | `/:locale/projects/:projectId` | `portal.projects.detail` | 项目详情 |
| GET | `/:locale/projects/:projectId/results` | `portal.projects.results` | 项目成果 |
| GET | `/:locale/projects/:projectId/apply` | `portal.projects.apply` | 活动报名 |
| GET | `/:locale/account` | `portal.account.profile` | 用户中心 |
| GET | `/:locale/account/edit` | `portal.account.edit` | 个人信息编辑 |
| GET | `/:locale/account/avatar` | `portal.account.avatar` | 修改头像 |
| GET | `/:locale/account/password` | `portal.account.password` | 修改密码 |
| GET | `/:locale/notifications` | `portal.notifications` | 通知中心 |
| GET | `/:locale/workspace/projects` | `workspace.projects.list` | 我的项目 |
| GET | `/:locale/workspace/projects/new` | `workspace.projects.create` | 新建项目 |
| GET | `/:locale/workspace/projects/:projectId` | `workspace.projects.detail` | 项目管理 |
| GET | `/:locale/workspace/projects/:projectId/edit` | `workspace.projects.edit` | 项目编辑 |
| GET | `/:locale/results` | `portal.results.list` | 公开成果库 |
| GET | `/:locale/results/:resultId` | `portal.results.detail` | 公开成果详情 |
| GET | `/:locale/403` | `portal.forbidden` | 403 页面 |
| GET | `/:locale/404` | `portal.notFound` | 404 页面 |
| GET | `*` | - | 重定向到 `/:locale/404`（偏好语言） |

portal 只有首页地图（`/:locale`）与 403 / 404 页面公开；项目库、项目详情、成果库、报名、用户中心、通知中心、我的项目及其子路由均标注 `meta.requiresAuth`，未登录时由守卫跨应用跳转到 unauth 登录页并保留当前语言。

首页地图只使用公开数据接口 `GET /api/public/map/locations` 与 `GET /api/public/map/activities`；项目库、项目详情、成果库等页面数据接口不走公开前缀，必须登录后访问。

## Unauth

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/unauth/` | - | 重定向到 `/unauth/:locale/login`（偏好语言） |
| GET | `/unauth/:locale/login` | `auth.login` | 登录 |
| GET | `/unauth/:locale/register` | `auth.register` | 注册 |
| GET | `/unauth/:locale/reset` | `auth.reset` | 找回密码 |

## Admin

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/admin/` | - | 重定向到 `/admin/:locale`（偏好语言） |
| GET | `/admin/:locale` | `admin.dashboard` | 审核首页 |
| GET | `/admin/:locale/reviews/projects` | `admin.projects.list` | 项目审核列表 |
| GET | `/admin/:locale/reviews/projects/:projectId` | `admin.projects.detail` | 项目审核详情 |
| GET | `/admin/:locale/reviews/outcomes` | `admin.outcomes.list` | 成果审核列表 |
| GET | `/admin/:locale/reviews/outcomes/:outcomeId` | `admin.outcomes.detail` | 成果审核详情 |
| GET | `/admin/:locale/records` | `admin.records` | 审核记录 |
| GET | `/admin/:locale/manage/projects` | `admin.manage.projects` | 项目管理 |
| GET | `/admin/:locale/map-config` | `admin.mapConfig` | 首页地图配置 |
| GET | `/admin/*` | - | 重定向到 `/admin/:locale`（偏好语言） |

admin 全部业务路由标 `meta.requiresAuth` 且 `roles: ["admin", "superadmin"]`；未登录跨应用跳登录页，角色不符由守卫跨应用回落到 portal 的 `/:locale/403`。

## Superadmin

超级管理员专属运维控制台，全部路由 `meta.requiresAuth` 且 `roles: ["superadmin"]`。

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/superadmin/` | - | 重定向到 `/superadmin/:locale`（偏好语言） |
| GET | `/superadmin/:locale` | `superadmin.dashboard` | 运维总览 |
| GET | `/superadmin/:locale/admins` | `superadmin.admins` | 管理员管理 |
| GET | `/superadmin/:locale/users` | `superadmin.users.list` | 用户管理列表 |
| GET | `/superadmin/:locale/users/:userId` | `superadmin.users.detail` | 用户详情 |
| GET | `/superadmin/:locale/governance` | `superadmin.governance` | 行为异常检测 |
| GET | `/superadmin/:locale/monitoring` | `superadmin.monitoring` | 流量监控 |
| GET | `/superadmin/:locale/alerts` | `superadmin.alerts` | 告警中心，`status` 可选 `firing`、`acknowledged`、`silenced`，省略时查看全部 |
| GET | `/superadmin/:locale/audit` | `superadmin.audit` | 操作日志，支持 `?targetUserId=123` 查看针对该用户的操作 |
| GET | `/superadmin/:locale/stats` | `superadmin.stats` | 运行统计 |
| GET | `/superadmin/*` | - | 重定向到 `/superadmin/:locale`（偏好语言） |

运维总览页在指标卡片下方含请求、访问、新增用户三张可切换时间范围的趋势图与审核状态分布环图，数据来自 `GET /api/superadmin/overview/trends`（接口文档见 `backend/README.md`）。

## 参数

| 参数 | 说明 |
| --- | --- |
| `:locale` | 语言段，ASCII，`zh` 或 `en`；非法值由守卫改写为默认语言。 |
| `:projectId` | 项目的业务 ID。 |
| `:resultId` | 公开成果的业务 ID。 |
| `:outcomeId` | 待审核成果的业务 ID。 |
| `:userId` | 运维控制台里用户的业务 ID。 |

## 跨应用跳转

跨包跳转由 `frontend/shared/navigation/app-links.js` 的 `crossAppUrl` / `goToAppRoute` 生成，只传逻辑目标 + 当前语言，`:locale` 随跳转保留（代入 `zh` 即 `/unauth/zh/login`、`/zh`，英文环境即 `/unauth/en/login`、`/en`）。

| 来源动作 | 逻辑目标 | 目标路径 |
| --- | --- | --- |
| portal / 控制台退出登录 | `login` | `/unauth/:locale/login` |
| unauth 登录成功、控制台返回平台首页 | `portalHome` | `/:locale` |
| 超级管理员切到 admin 控制台 | `adminHome` | `/admin/:locale` |
| 超级管理员切到 superadmin 控制台 | `superadminHome` | `/superadmin/:locale` |
| 角色不符被门禁拦截 | `forbidden` | `/:locale/403` |
