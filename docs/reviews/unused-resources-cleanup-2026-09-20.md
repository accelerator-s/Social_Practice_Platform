# 废弃代码复查与清理（2026-09-20）

基于 [9 月 18 日盘点](unused-resources-audit-2026-09-18.md) 重新检查，并直接删除确认废弃的代码。原报告保留，本文记录本轮处理结果。

## 检查范围与方法

- 前端四个应用、共享模块、99 个 Vue 组件、静态资源、构建配置、巡检脚本与 npm 依赖。用 Babel 解析静态 import、动态 import 和导出，从四个 `main.js` 追踪可达文件，同时处理 CSS 引用与路径别名。清理前 177 个源码/样式/着色器文件中，只有 `resizeMixin.js` 无入口可达；删除死函数后继续清理其独占依赖。
- 检查 JS 导出、组件方法和计算属性、局部绑定、图标键及地图内部调用链。未使用的 catch 参数，以及对象解构中用于排除字段的变量，不按废弃业务逻辑处理。
- 后端 235 个生产 Java 文件、29 个测试 Java 文件：反查类、方法、仓储查询、常量和 import；结合 Spring 注解、JPA 字段访问、DTO 响应映射判断运行时用途。
- 复查配置、Maven 依赖、25 份 Flyway 迁移、仓库忽略规则及原报告涉及的文档。字体许可、历史报告、迁移链和运行时上传数据保留。

静态检查覆盖整个源码目录，但不能证明所有运行时路径。CSS 类、国际化键、Spring/JPA 入口和外部客户端不能仅凭字符串零命中判死；未对这些内容做批量删除。

## 已删除

### 前端

1. `resizeMixin.js`。
2. `updateProfile`、`fetchAllActivities`、`createLabelMaterial`、`createFlatMaterial` 四个未调用导出。
3. 随材质工厂一起废弃的 `label.frag`、`flat.vert`、`flat.frag` 及三个 import。保留地图实际使用的填充着色器。
4. `pin`、`leaf`、`external`、`play` 四个无使用方的图标。
5. `howler` 依赖及锁文件对应条目，未升级其他依赖。
6. `AccountCenter.vue` 的 `profileMeta` 计算属性。
7. 地图中无人调用的 `Experience.onMapReady`、`ChinaMap.revealContent`，以及仅由废弃入口驱动的 `onRevealDone`、回调转交和 `_revealDone` 状态。现行 `revealMapContent`、`revealFill`、`dropMarkers` 的 Promise 流程保留。

### 后端

1. `GET /api/admin/projects` 及其独占的 `AdminProjectReviewService.listManaged`。现行 `/managed` 接口及 `AdminProjectOperationService.listManaged` 保留。既有项目集成测试增加旧路径返回 404 的断言，并继续验证现行项目列表和上下架。
2. `PermissionService` 的 `permissionsOf`、`requireSelf`、`requireSelfOrAdmin`、`requireAdmin`、`requireSuperadmin`、`isSuperadmin`；保留实际使用的鉴权方法。
3. `ProjectAccessService.isOwner`。
4. `OutcomeRepository.findByProjectIdOrderBySubmittedAtDesc`、`findByIdAndProjectIdIn`。
5. 24 个无代码或测试调用的实体访问方法：

| 实体 | 删除的方法 |
| --- | --- |
| GovernanceFlag | getDetectedAt |
| RequestMetricBucket | getBucketStart、getTotalMillis |
| OpsAlert | getFirstFiredAt |
| EmailVerificationCode | getPurpose、getConsumedAt |
| AuthSession | getTokenHash、getLastSeenAt、getUserAgent |
| Notification | getRecipientUserId、setRecipientUserId、setTemplateKey、setPayloadJson、setResourceType、setResourceId |
| ProjectLocation | getSeq |
| ProjectMembership | getRequestedBy、getLeaveRequestedAt |
| Project | setPencilColor、setPaperColor、setCameraRotationY、setCameraRotationX、setCameraElevation |
| User | setAvatarColor |

这些实体的 JPA 注解位于字段上，接口响应由 DTO 组装；本轮只删除方法，不删持久化字段，也不改数据库。

6. `PermissionService`、`AlertRuleService`、`GovernanceScanService`、`AccountService`、`ProjectMemberViewService` 中共五条无用 import。
7. 本机被忽略的 `backend/.env` 中已无绑定的 `APP_EMAIL_SMTP_ENABLED`；未记录或修改 SMTP 凭据。

## 配置与文档

- 补齐 `.env.example` 的 `APP_UPLOAD_DIR`。
- 修正后端 README 的迁移版本、通知模块、SMTP 要求、工作台提交/重提接口；补充单字段资料更新和资料完善接口。
- 在 `API.md` 补齐资料编辑、头像、新建项目、管理员管理四条路由。这些是静态路径，不引入新的路由参数。
- 为三个已有认证页面巡检脚本补充 npm 入口。
- `.inspection/`、`.backups/` 加入共享 `.gitignore`。数据库快照取消 Git 跟踪，原文件仍保存在本机；未清除 Git 历史。
- `.claude/CLAUDE.md` 改为指向 `../.codex/AGENTS.md` 的相对符号链接，两种工具入口共用原有约定。

## 复核后保留

- `GET /api/activities`：有独立的全站活动目录语义，报名及项目集成测试仍验证其可见性和报名状态；仅前端封装无人使用，不能据此断定接口废弃。
- `PUT /api/account/profile`：批量更新资料仍有集成测试；它与单字段 PATCH 的请求语义不同。本轮删除无人调用的前端封装，保留后端接口。
- `RetiredProjectUploads`、成果旧链接字段、数据库映射字段、Spring 扫描入口和历史迁移仍有运行时或数据用途。

## 验证

- 前端四应用生产构建通过。Vite 仍报告部分分包超过 500 kB，未将体积告警混入本次废弃代码清理。
- 后端全量测试：170 项通过，0 失败、0 错误、0 跳过。
- 增补旧接口断言后的 `ProjectIntegrationTest`：14 项通过，0 失败、0 错误。
- 独立 H2 后端与四应用开发服务上的既有页面巡检：桌面亮暗主题共 72 次，全部 `ok`，脚本/接口/导航错误、横向溢出、破图均为 0。测试库无项目与成果数据，10 条需要真实业务 ID 的详情路由跳过；本轮未执行手机和平板巡检。
- 自动视觉检测在 8 次页面检查中提示低对比度，并对空数据页面提示首屏留白；这些提示未计作功能通过的依据，也未在本次清理中修改视觉样式。截图和原始结果位于 `/tmp/unused-audit-inspect/report.json`。脚本末行的“3视口x2主题”是固定文案，实际范围以报告中的 `device=desktop` 为准。
- 前后端源码行数检查：没有超过 750 行的文件。`git diff --check` 通过。
