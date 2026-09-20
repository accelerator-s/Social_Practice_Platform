# 废弃资源巡检（2026-09-18）

只做盘点，不动代码。范围：frontend/（apps、shared、public、scripts、package.json）、backend/（src/main、配置、pom、迁移）、根目录文档与仓库杂项。排除 node_modules、dist、target 等生成产物。

判定口径：全仓库反查引用（别名 `@shared` / `@app` 与相对路径两种写法都搜过），零命中且不属于 Spring 扫描入口、Flyway 历史链、运行时数据目录的，记「确认」；动态拼接、仅测试引用、仅文档引用的，记「疑似」。

---

## 一、前端：确认零引用

### 1. 整文件

- `frontend/shared/components/behaviors/resizeMixin.js` — 全仓库无 import；配套约定的 `onResized` 钩子也无任何组件定义，即使引入也不会生效。整份 mixin 是死文件。

### 2. 导出后无人调用的函数

| 位置 | 符号 | 说明 |
| --- | --- | --- |
| `frontend/shared/data/account.js:40` | `updateProfile` | 仅声明行。同文件 `updateProfileField` 在 `AccountCenter.vue:114` 有真实调用，两者不是一回事，不要连带删。 |
| `frontend/shared/data/api.js:38` | `fetchAllActivities` | 仅声明行。同文件 `fetchPublicMapActivities` 在用。 |
| `frontend/shared/three/materials.js:40` | `createLabelMaterial` | 仅声明行。同文件 `createFillMaterial` / `createBorderMaterial` / `createMarkerMaterial` 等被 Province、Marker、ChinaMap 引用。 |
| `frontend/shared/three/materials.js:68` | `createFlatMaterial` | 同上。 |

### 3. 图标数据集中的闲置键

`frontend/shared/resources/icons/index.js` 的 `ICONS` 里，`pin`（:46）、`leaf`（:92）、`external`（:100）、`play`（:108）四个键在组件与导航配置中均无 `name` 引用。其余键都能对上（含 `sun`/`moon` 这类动态取值）。

### 4. npm 依赖

- `frontend/package.json:30` 的 `howler@2.2.0` — 源码、构建配置、HTML 里搜 `howl` 零命中，没有任何 import。依赖表里其余包都有出处：`three`/`gsap`/`echarts`/`markdown-it`/`vue-i18n`/`vue-meta`/`@amap/amap-jsapi-loader` 均被业务代码引用；`vite`、`vite-plugin-vue2`、`vite-plugin-glsl`、`vue-template-compiler`、`concurrently`、`playwright` 属构建链或脚本入口，不算废弃。

### 5. 前端查过、未发现问题的部分

- 99 个 `.vue` 组件全部有外部引用（路由懒加载、父组件 import 或导航配置），无孤儿组件。
- `frontend/public` 下 13 个文件（字体、geojson、噪声图、登录页背景、logo）均被样式或代码引用。fonts 目录里的 README/OFL/LICENSE 是许可文本，无代码引用属正常。
- `shared/router/route-names.js` 的路由常量均有注册或跳转方；`portal.notFound` 只在路由表出现，但由 `path: "*"` 可达。
- 全仓库 js/vue/css 中没有 `TODO`/`FIXME`/`deprecated`/`unused`/`if(false)` 一类标记，也没有整块被注释掉的代码。
- `package.json` scripts 指向的 `vite.*.config.js` 与 `scripts/inspect.mjs` 都存在。

---

## 二、后端：接口、配置、注释

### 1. 前端零调用的接口

- `GET /api/admin/projects` — `AdminProjectController.java:52-55`（方法名 `managed`，语义「已审项目列表」，`backend/README.md:147` 有记载）。前端 admin 数据层只打 `/admin/projects/reviews`、`/reviews/{id}`、`/review-stats`、`/managed`、`/published`（`frontend/shared/data/review.js`、`admin.js`），精确路径 `/admin/projects` 无调用；后端集成测试也只测带子路径的接口。确认两端都无人用。

### 2. 疑似：前端侧已断链的接口

- `GET /api/activities`（全站活动目录）— `ActivityCatalogController.java:20-36`。前端唯一的封装是上文的死函数 `fetchAllActivities`，等于前端零调用。但后端集成测试（`ActivityRegistrationIntegrationTest.java:109` 等、`ProjectIntegrationTest.java:412`）和 `backend/README.md:115` 都还在用它，且同一 Controller 下的报名/取消报名接口（`POST /{id}/register`、`DELETE /{id}/registration`）是活的，不能整类删除。倾向判断：全局活动目录这条产品路径没做进前端，接口与封装函数一起闲置；要不要留，取决于后续是否还打算做全站活动列表页。

### 3. 代码里读不到的配置项

- `backend/.env` 中的 `APP_EMAIL_SMTP_ENABLED` — 全仓库无 `app.email.smtp.enabled` 绑定，`SmtpEmailProperties` 只绑 `from`；`.env.example` 也没这一项。是改配置方案后留下的死变量。（本机 `.env` 里同段还有真实 SMTP 账号与密钥，本报告不摘录；该文件已被根 `.gitignore` 忽略。）
- `backend/.env.example` 未列 `APP_UPLOAD_DIR`，而 `application.yml` 有 `APP_UPLOAD_DIR: ${APP_UPLOAD_DIR:./uploads}` 引用。不算废弃，是示例文件缺项。

### 4. 命名像废弃、实际在用的（不要误删）

- `project/maintenance/RetiredProjectUploads.java` — 名字带 retired，实际是运行中的清理任务，有对应测试 `RetiredProjectUploadsTest`。
- `outcome/domain/Outcome.java:36` 的 `Legacy link fields...` 字段 — 仍被 `OutcomeMediaUrls.java:12,20` 读取，属兼容读取，不是死代码。
- `BaseSelect.vue:2`「对外 API 与旧版一致」、`materials.js:19`、`Province.js:3` 的「旧版」注释 — 都是解释现行实现缘由的说明文字，旧实现文件本身不在仓库里。

### 5. 后端查过、未发现问题的部分

- 245 个 Java 类逐个按类名反查：除 Controller、`Application`、定时 Job、`SecurityConfig`、`GlobalExceptionHandler`、`RequestMetricsFilter`、`UploadStaticConfig`、`RequiredConfigEnvironmentPostProcessor`、`BootstrapUserRunner` 等 Spring 扫描/注册入口外，无零引用类。
- `PermissionKeys`、`PermissionCatalog`、`LocationSeqs`、`ProjectJson`、`ProjectImages`、`OutcomeMediaUrls`、`SafeImagePipeline`、`EmailSender` 等核心工具与常量类的公开成员均有调用方。
- `application.yml` 的 `app.*` 配置项与 14 个 `@ConfigurationProperties` 记录逐一比对，无读不到的项；`app.ops.scheduling.enabled` 由 `@ConditionalOnProperty` 消费。
- `pom.xml` 按 import 判定的依赖均有源码引用；mysql-connector、flyway 系列、h2、spring-boot-starter-test、spring-boot-maven-plugin 属运行时/测试/构建用途。
- `src/main/resources` 只有 `application.yml`、`META-INF/spring.factories`、`db/migration/V1–V25`，无 mapper XML、无孤儿 SQL。`V9` 与 `V21`、`V25` 是迁移历史链（建 token → 删 token；删服务端草稿），不是残留文件。

---

## 三、文档与代码脱节

### 1. `backend/README.md`

| 位置 | 文档写的 | 代码现状 |
| --- | --- | --- |
| :66 | Flyway「V1__auth_mvp … V20__project_content_markdown」 | 迁移目录已到 `V25__remove_server_project_drafts.sql`，V21–V25 未提及 |
| 模块树 :40-63 | 列了 account/auth/project/activity/outcome/publicmap/amap/superadmin/support/user | 实际还有 `com/sjtu/notification/`，整包漏列（通知中心在正文「已落地闭环」里反而写了） |
| :80 | `POST /api/auth/register`「默认关闭 SMTP」 | `RequiredConfigEnvironmentPostProcessor` 强制校验 `MAIL_*`，缺失拒绝启动；`.env.example` 也写明必填。文档说法与启动行为相反 |
| :127-130 | `POST /api/workspace/projects`（新建）、`PUT /api/workspace/projects/{id}`（四步编辑保存）、`POST /api/workspace/projects/{id}/submit`、`POST /api/workspace/projects/{id}/content-images` | `WorkspaceProjectController` 现有映射为：`GET /`、`GET /stats`、`GET /{id}`、`POST /submit`（JSON 与 multipart 各一份）、`POST /{id}/resubmit`（同上）。文档里那四条在控制器中均无对应方法。结合 `V25` 删除服务端草稿、前端改为本地自动保存（见 `docs/reviews/local-autosave-2026-09-16.md`），这几行是改造前的旧接口描述 |

### 2. `API.md`

路由表落后于 `frontend/shared/router/route-names.js` 与实际 router：

- portal 缺 `/:locale/account/edit`（个人信息编辑）、`/:locale/account/avatar`（修改头像）、`/:locale/workspace/projects/new`（新建项目）。这三条在 `frontend/scripts/inspect.mjs:31-35` 的巡检 URL 列表里，路由名分别对应 `portal.account.edit`、`portal.account.avatar`、`workspace.projects.create`。
- superadmin 缺 `/:locale/admins`（管理员管理，`superadmin.admins`，`inspect.mjs:53` 在访问）。
- 「参数」表也没有上述路由涉及的补充说明。其余应用前缀、跨应用跳转约定与代码一致。

### 3. 重复文件

- `.codex/AGENTS.md` 与 `.claude/CLAUDE.md` 内容完全相同（`cmp` 逐字节一致），两份都被 git 跟踪。改项目约定时容易只改一份。

---

## 四、仓库卫生（非代码废弃）

1. **`.backups/social_practice-pre-v25-20260917-135530.sql` 被 git 跟踪** — V25 迁移前的一次性数据库快照，约 153 KB。备份本身有用，但进不进版本库需要定个规矩；目前是仓库里唯一被跟踪的 dump 类文件。
2. **`.inspection/` 只写在 `.git/info/exclude`，不在 `.gitignore`** — 目录内约 40 个文件（2026-09-12 ~ 09-16 的巡检日志，单份最大约 4.9 MB；`seed.mjs`、`*-browser.mjs`、`edit-*.py`、`server-local.py` 等一次性脚本；`uploads`/`local-uploads`/`private-uploads` 三个隔离测试用的图片目录）。`info/exclude` 是本机私有配置，不随仓库分发，换机器或新克隆会看到整个目录处于未跟踪状态。注意：应用真正依赖的是 `backend/uploads/` 与 `backend/private-uploads/`（`application.yml` 的 `APP_UPLOAD_DIR` 指向），那两个已被 `backend/.gitignore` 正确忽略，与 `.inspection` 下的 fixture 无关。
3. **`frontend/scripts/` 三个巡检脚本无 npm 入口** — `inspect-login.mjs`、`inspect-auth-theme.mjs`、`inspect-auth-alignment.mjs` 未登记进 `package.json` scripts，但被 `docs/reviews/login-replica-2026-09-17.md`、`auth-theme-2026-09-18.md` 以 `node scripts/...` 方式引用，属在用，只是只能手敲命令跑。不算废弃，记一笔入口缺失。
4. `backend/.env.example` 缺 `APP_UPLOAD_DIR`（见第二节第 3 条）。
5. `docs/reviews/` 下 9 篇历史巡检报告（2026-09-11 ~ 09-18）与截图资产仍在使用，本次角度（废弃资源与文档脱节）与既往报告（视觉、交互、图片显示、登录页复刻）不重叠。

---

## 五、汇总

| 类别 | 数量 | 条目 |
| --- | --- | --- |
| 前端死文件 | 1 | `resizeMixin.js` |
| 前端死函数 | 4 | `updateProfile`、`fetchAllActivities`、`createLabelMaterial`、`createFlatMaterial` |
| 图标闲置键 | 4 | `pin`、`leaf`、`external`、`play` |
| 未使用依赖 | 1 | `howler` |
| 后端确认闲置接口 | 1 | `GET /api/admin/projects` |
| 后端疑似闲置接口 | 1 | `GET /api/activities`（连带前端死封装） |
| 死配置项 | 1 | `.env` 的 `APP_EMAIL_SMTP_ENABLED` |
| 文档脱节点 | 6+ | README 迁移版本、notification 漏列、SMTP 表述、workspace 四条旧接口；API.md 缺 4 条路由 |
| 仓库卫生 | 3 | `.backups` 被跟踪、`.inspection` 未入共享 ignore、`.codex/AGENTS.md` 重复 |

`fetchAllActivities` 与 `GET /api/activities` 是同一条断链的两端，清理时应一并决策。`GET /api/admin/projects` 前后端都无调用，相对独立。

组件层、静态资源层、后端类/方法/依赖/迁移层本轮未发现确认废弃项。

---

## 六、方法与局限

- 引用关系靠静态 grep，覆盖了 import、路由表、导航配置、字符串路径拼接的常见写法；对完全运行时拼接、反射或外部系统调用无法静态证实，相关条目已标「疑似」。
- 后端接口的「前端零调用」只核了本仓库前端与本仓库测试；若有外部客户端（运维脚本、第三方）在用，静态检查看不到。
- 未跑构建与测试：本轮不改代码，报告中的每条结论都以文件路径与行为证据为准，可按上文位置逐条复核。
- 历史巡检报告见 `docs/reviews/`，本轮未重复其视觉与交互结论。
