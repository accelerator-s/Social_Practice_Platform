# API 路由文档

路由名唯一来源是 `frontend/shared/router/route-names.js` 的 `ROUTE` 常量，命名为 `命名空间.资源.动作`。

URL 结构统一为 **`{应用部署前缀}/:locale/{页面路径}`**：语言段 `:locale` 永远紧跟在各应用自己的 base 之后。portal 的 base 是 `/`，所以语言段是整条 URL 的首段（`/:locale/...`）；unauth、admin 的 base 分别是 `/unauth/`、`/admin/`，语言段排在该前缀之后（`/unauth/:locale/...`、`/admin/:locale/...`）。

`:locale` 取值为 ASCII（当前 `zh` / `en`，默认 `zh`），由 `guards.js` 校验，非法值（如 `fr`）在同名路由内被改写为默认语言。下表路径中的 `:locale` 代入 `zh` 或 `en` 即为实际地址（如 `/zh/projects`、`/en/projects`、`/admin/en/records`）。重定向与跨应用跳转都跟随用户当前/记住的语言，不写死 `zh`。

## 应用入口

| 应用 | 构建目录 | 生产路径前缀 | 本地开发地址 |
| --- | --- | --- | --- |
| portal | `frontend/dist/portal` | `/` | `http://localhost:5173` |
| unauth | `frontend/dist/unauth` | `/unauth/` | `http://localhost:5174` |
| admin | `frontend/dist/admin` | `/admin/` | `http://localhost:5175` |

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
| GET | `/:locale/account/password` | `portal.account.password` | 修改密码 |
| GET | `/:locale/notifications` | `portal.notifications` | 通知中心 |
| GET | `/:locale/workspace/projects` | `workspace.projects.list` | 我的项目 |
| GET | `/:locale/workspace/projects/:projectId` | `workspace.projects.detail` | 项目管理 |
| GET | `/:locale/workspace/projects/:projectId/edit` | `workspace.projects.edit` | 项目编辑 |
| GET | `/:locale/results` | `portal.results.list` | 公开成果库 |
| GET | `/:locale/results/:resultId` | `portal.results.detail` | 公开成果详情 |
| GET | `/:locale/403` | `portal.forbidden` | 403 页面 |
| GET | `/:locale/404` | `portal.notFound` | 404 页面 |
| GET | `*` | - | 重定向到 `/:locale/404`（偏好语言） |

标注 `meta.requiresAuth` 的路由（报名、用户中心、修改密码、通知中心、我的项目及其子路由）未登录时由守卫跨应用跳转到 unauth 登录页并保留当前语言。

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
| GET | `/admin/:locale/governance` | `admin.governance` | 平台治理 |
| GET | `/admin/:locale/records` | `admin.records` | 审核记录 |
| GET | `/admin/*` | - | 重定向到 `/admin/:locale`（偏好语言） |

## 参数

| 参数 | 说明 |
| --- | --- |
| `:locale` | 语言段，ASCII，`zh` 或 `en`；非法值由守卫改写为默认语言。 |
| `:projectId` | 项目的业务 ID。 |
| `:resultId` | 公开成果的业务 ID。 |
| `:outcomeId` | 待审核成果的业务 ID。 |

## 跨应用跳转

跨包跳转由 `frontend/shared/navigation/app-links.js` 的 `crossAppUrl` / `goToAppRoute` 生成，只传逻辑目标 + 当前语言，`:locale` 随跳转保留（代入 `zh` 即 `/unauth/zh/login`、`/zh`，英文环境即 `/unauth/en/login`、`/en`）。目前只有两个跨应用目标：`portalHome` 与 `login`。

| 来源动作 | 逻辑目标 | 目标路径 |
| --- | --- | --- |
| portal 退出登录 | `login` | `/unauth/:locale/login` |
| unauth 登录成功 | `portalHome` | `/:locale` |
| admin 返回平台首页 | `portalHome` | `/:locale` |
