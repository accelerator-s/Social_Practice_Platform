# API 路由文档

## 应用入口

| 应用 | 构建目录 | 生产路径前缀 | 本地开发地址 |
| --- | --- | --- | --- |
| portal | `frontend/dist/portal` | `/` | `http://localhost:5173` |
| unauth | `frontend/dist/unauth` | `/unauth/` | `http://localhost:5174` |
| review | `frontend/dist/review` | `/review/` | `http://localhost:5175` |

## Portal

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/` | - | 重定向到 `/zh` |
| GET | `/zh` | `Home` | 首页 |
| GET | `/zh/library` | `ProjectLibrary` | 项目库 |
| GET | `/zh/project/:id` | `ProjectDetail` | 项目详情 |
| GET | `/zh/project/:id/results` | `ResultDetail` | 项目成果 |
| GET | `/zh/project/:id/register` | `ProjectApplication` | 活动报名 |
| GET | `/zh/account` | `AccountCenter` | 用户中心 |
| GET | `/zh/account/password` | `AccountPassword` | 修改密码 |
| GET | `/zh/notifications` | `NotificationCenter` | 通知中心 |
| GET | `/zh/my-projects` | `MyProjects` | 我的项目 |
| GET | `/zh/my-projects/project/:id` | `MyProjectManage` | 项目管理 |
| GET | `/zh/my-projects/project/:id/edit` | `MyProjectEdit` | 项目编辑 |
| GET | `/zh/results` | `PublicResults` | 公开成果库 |
| GET | `/zh/result/:id` | `PublicResultDetail` | 公开成果详情 |
| GET | `/zh/403` | `PageForbidden` | 403 页面 |
| GET | `/zh/404` | `PageNotFound` | 404 页面 |
| GET | `*` | - | 重定向到 `/zh/404` |

参数：

| 参数 | 说明 |
| --- | --- |
| `:id` | 项目、成果或管理对象的业务 ID。 |

## Unauth

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/unauth/` | - | 重定向到 `/unauth/zh/login` |
| GET | `/unauth/zh/login` | `AuthLogin` | 登录 |
| GET | `/unauth/zh/register` | `AuthRegister` | 注册 |
| GET | `/unauth/zh/reset` | `AuthReset` | 找回密码 |

## Review

| 方法 | 路由 | 路由名 | 页面 |
| --- | --- | --- | --- |
| GET | `/review/` | - | 重定向到 `/review/zh` |
| GET | `/review/zh` | `ReviewDashboard` | 审核首页 |
| GET | `/review/zh/projects` | `ProjectReviewList` | 项目审核列表 |
| GET | `/review/zh/projects/:id` | `ProjectReviewDetail` | 项目审核详情 |
| GET | `/review/zh/outcomes` | `OutcomeReviewList` | 成果审核列表 |
| GET | `/review/zh/outcomes/:id` | `OutcomeReviewDetail` | 成果审核详情 |
| GET | `/review/zh/governance` | `ReviewGovernance` | 平台治理 |
| GET | `/review/zh/records` | `ReviewRecords` | 审核记录 |
| GET | `/review/*` | - | 重定向到 `/review/zh` |

参数：

| 参数 | 说明 |
| --- | --- |
| `:id` | 待审核项目或成果的业务 ID。 |

## 跨应用跳转

| 来源动作 | 目标 |
| --- | --- |
| portal 退出登录 | `/unauth/zh/login` |
| unauth 登录成功 | `/zh` |
| unauth 返回用户中心 | `/zh/account` |
| review 返回平台首页 | `/zh` |
