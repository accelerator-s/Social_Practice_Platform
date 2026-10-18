# 全流程人工模拟巡检（2026-10-18）

用系统 Playwright（Chromium，zh-CN 语言环境）按真实用户的点击顺序走完一个项目的完整生命周期：负责人申报 → 管理员驳回 → 负责人修改重报 → 管理员通过 → 邀请与申请组队 → 负责人建成果分类 → 队员上传五类成果 → 管理员审核 → 驳回成果重报 → 公开成果库展示。共发现 14 项问题，全部修复并在浏览器里复验；第二轮又在其余页面找出 7 项交互问题并修复（见「第二轮」一节）。

## 测试数据

直接写入本地 MySQL `social_practice`。注册要走真实 SMTP 验证码，因此测试账号用 BCrypt 哈希直接插入，资料已补全。

| 账号 | 角色 | 密码 |
| --- | --- | --- |
| demo.leader@demo.test | 学生，项目负责人 | Demo2026ok |
| demo.member1@demo.test | 学生，受邀加入 | Demo2026ok |
| demo.member2@demo.test | 学生，主动申请加入 | Demo2026ok |
| demo.admin@demo.test | 管理员 | Demo2026ok |

产生的业务数据：

- 项目 13「嘉兴南湖乡村振兴调研」：已通过、在线，3 名成员，2 个成果分类，7 项成果（图片 2、视频 1、PDF 1、Word 1、文字 1、链接 1）。
- 项目 14「闵行社区老年数字助老服务」：已通过。

文件都是本地生成的样例：PNG/JPEG 色块图、3 秒 ffmpeg 测试片、3 页 PDF、纯文本 DOCX。清理时删除上述 4 个账号及其项目即可；成果文件位于 `backend/uploads` 下的随机文件名中。

**需要说明的一次误操作**：测试「撤回邀请」时，我向真实用户 accelerators@sjtu.edu.cn 发出过一条邀请。该邀请已经撤回（membership 状态为 CLOSED，对方看不到），对方收到的那条站内通知也已从 `notifications` 表删除。之后的操作只用演示账号。

## 流程结果

| 环节 | 结果 |
| --- | --- |
| 登录（4 个账号） | 通过，均落到门户首页 |
| 四步申报：基础信息、高德选点 ×2、Markdown 正文、预期成果、行程日期与关联地点 | 通过；同一会话内刷新后，本地草稿能恢复到第 2 步 |
| 管理员驳回（含空意见校验）→ 通知 → 负责人编辑重报 | 通过 |
| 管理员通过 → 上线 | 通过（`on_homepage` 仍为 0，需要另在首页地图配置中加入） |
| 邮箱邀请 → 受邀人从通知进入并接受 | 通过 |
| 开启招募 → 队员带理由申请 → 负责人同意 | 通过 |
| 建分类 → 批量图片、视频、PDF、Word、文字、链接 | 通过 |
| 成果审核：通过 6 项、驳回 1 项 → 队员改标题说明后重新提交 | 通过 |
| 公开成果库：全部 / 按项目 / 按类型筛选 | 通过 |

## 问题与处理

| 编号 | 类型 | 问题 | 处理 |
| --- | --- | --- | --- |
| F1 | 文案 | 两个地点显示成「浙江省 · 等1地」。中文「等N地」应计总数，中间也不该有分隔点 | 已修：「浙江省等2地」；英文为「Zhejiang +1 more」 |
| F2 | 视觉 | 「我的项目」为空时用警告三角，像出错 | 已修：改为旗帜图标 |
| F3 | 视觉 | 日期选择器月份用原生 `input[type=month]`，英文浏览器里中文界面会显示「October 2026」 | 第二轮已修：改为自绘年月面板，见下文 |
| F4 | 交互 | 驳回时没填意见，弹出全屏模态，而意见框就在旁边 | 已修：意见框标红，下方直接提示 |
| F5 / F12 | 交互 | 项目审核点按钮立即生效、没有确认；成果审核有确认。两处不一致，且审核结论不可撤销 | 已修：项目通过和驳回前都要确认，文案写明后果 |
| F6 | 文案 | 同一待审状态，负责人端显示「待处理」，管理端显示「待审核」 | 已修：统一为「待审核」 |
| F7 | 前后端 | 发出邀请后，负责人看不到待接受的邀请，也无法撤回；后端只提供申请类待办接口；发送成功没有任何提示 | 已修，见下文 |
| F8 | 前后端 | 邀请框提示「交大邮箱」，后端只做通用邮箱格式校验 | 第二轮已修：前后端都只允许 @sjtu.edu.cn，见下文 |
| F9 | 交互 | 受邀人只能看到项目名，无法先查看项目再决定接受 | 已修：项目名链接到公开详情页 |
| F10 | 视觉 | 管理端成果审核列表里，没有封面的视频、文档、文字、链接都是同样的灰块 | 已修：显示类型图标和类型名 |
| F11 | 视觉 | 链接成果审核详情里「打开原网页」和「原始资源 · 查看原件」指向同一地址 | 第二轮已修：合并为媒体区里的一个入口 |
| F13 | 视觉 | 公开成果卡片没有封面时，标题出现两次；文字成果的摘要直接显示 `## **` 等 Markdown 源码 | 已修，见下文 |
| F14 | 前后端 | 队员能在管理页看到队友的待审成果和预览按钮，但文件接口只允许提交人、负责人和管理员访问，缩略图和预览都返回 404 | 第二轮已修：项目成员可读本项目成果文件，项目外仍 404 |
| — | 主题 | 成果上传页操作繁琐、和站内风格不一致，提交前看不到展示效果 | 已重做，见下文 |

### 成果上传页重做

原来的表单是一列从上到下排的字段：类型藏在下拉框里，文件只能点按钮选，选好后只显示文件名；封面按钮占满整行，批量上传时标题框仍要求必填；提交后也没有任何提示。

![改前](assets/e2e-walkthrough/before-outcome-form.png)

新表单分三步，右侧同步显示成果库卡片预览：

1. **内容类型**：五张图标卡平铺，每张写明格式（PNG / JPEG、MP4、PDF / Word 等）。
2. **内容**：文件区支持点击或拖入；图片显示缩略图，其他文件显示类型图标、名称、大小和移除按钮。不合规的文件会在提示里点出文件名。重新提交时注明「不选新文件则沿用原文件」。
3. **标题与分类**：多文件时标题框置灰，提示「按文件名命名」，提交按钮改为「提交 N 项」。图片成果不再显示封面选项，因为图片本身就是封面。

右侧预览按公开成果库卡片的样式拼出封面、类型角标、标题和分类，提交人可以看到审核通过后的实际效果。

![文档成果](assets/e2e-walkthrough/outcome-form-document.png)
![批量图片](assets/e2e-walkthrough/outcome-form-batch.png)

成果列表也一并调整：

- 每项左侧有缩略图或类型图标。
- 顶部统计「待审核 / 已通过 / 被驳回」的数量。
- 被驳回的条目浅红底，意见前标「驳回意见：」。
- 提交后显示「已提交 N 项成果，等待管理员审核。」

![改前列表](assets/e2e-walkthrough/before-outcome-panel.png)
![改后列表](assets/e2e-walkthrough/outcome-panel-list.png)

手机宽度（390px）下没有横向溢出，预览移到表单下方；深色主题也已核对：

![手机](assets/e2e-walkthrough/outcome-form-mobile.png)
![深色](assets/e2e-walkthrough/outcome-panel-dark.png)

### 公开成果卡片与审核列表

没有封面的卡片改为浅绿底，显示类型图标和纯文本摘要，标题只在卡片下方出现一次。摘要经 markdown-it 解析后只取文本节点，不经过 HTML 渲染，「`html:false` 是唯一 XSS 防线」这一约定不受影响。

![改前](assets/e2e-walkthrough/before-public-results.png)
![改后](assets/e2e-walkthrough/public-results-cards.png)
![审核列表](assets/e2e-walkthrough/admin-outcome-list.png)

### 邀请列表与撤回（F7）

新增两个接口，只有项目负责人可调用，项目须已通过审核：

- `GET /api/workspace/projects/{projectId}/member-invitations`：列出待接受的邀请。
- `DELETE /api/workspace/projects/{projectId}/member-invitations/{membershipId}`：撤回邀请，返回 `{ok: true}`。membership 状态改为 `CLOSED`，不另发通知。

非负责人调用返回 404；重复撤回返回 404 `MEMBERSHIP_NOT_FOUND`。撤回后可以重新邀请同一人。回归测试为 `ProjectMembershipIntegrationTest.ownerSeesAndWithdrawsPendingInvitations`。

前端在「邀请成员」卡片中列出待接受的邀请，可撤回（需二次确认）。发送成功后在输入框下方提示「已向 xxx 发出邀请」。原本存在却未使用的 `inviteHint` 文案，也接到了这张卡片上。

![邀请](assets/e2e-walkthrough/members-pending-invitation.png)
![审核确认](assets/e2e-walkthrough/admin-project-confirm.png)

## 第二轮（同日，按决定处理剩余项并补查其余页面）

### 剩余 4 项的处理

- **只能邀请交大邮箱（F8）**：后端把注册里的域名校验抽成 `support/email/SjtuEmail`，注册、找回密码、成员邀请共用，非交大邮箱返回 400 `INVALID_EMAIL_DOMAIN`。前端邀请框右侧固定显示 `@sjtu.edu.cn`，只填前缀会自动补全（与登录的免后缀规则一致）；填了别的域名，输入框标红并在下方提示，不再弹窗。
- **月份控件（F3）**：点日期弹层顶部的年月标题，展开「年份翻页 + 12 个月」面板（`shared/components/ui/form/date/MonthPicker.vue`），文字跟随界面语言；面板打开时外层的月份箭头隐藏，避免两排箭头。
- **重复入口（F11）**：审核详情的「原始资源 · 查看原件」一行删除，入口只保留在媒体区。公开成果详情同样处理：链接和文档不再额外显示「查看原始资源」，只有图片、视频保留。
- **成员读成果文件（F14）**：`OutcomeFileAccessService` 的权限改为「提交人 / 管理员 / 本项目在队成员（含负责人）」，与管理页可见范围一致；项目外的人仍然拿不到。补了回归断言。

![只能邀请交大邮箱](assets/e2e-walkthrough/invite-sjtu-only.png)
![年月面板](assets/e2e-walkthrough/date-month-panel.png)
![审核详情只留一个入口](assets/e2e-walkthrough/admin-link-merged.png)

### 补查其余页面发现并修复的问题

| 编号 | 页面 | 问题 | 处理 |
| --- | --- | --- | --- |
| U1 | 项目详情 → 活动报名 | 「取消报名」点了立即释放名额，没有确认；确认文案 `withdrawConfirm` 中英都有却从未使用 | 取消前先确认 |
| U2 | 移动端顶栏菜单 | 抽屉面板盖住了右上角的关闭按钮，只能点遮罩关闭；Esc 也无效 | 关闭按钮提到面板上方，Esc 可关闭 |
| U3 | 项目详情 | 从项目库点进来，返回链接仍是「返回地图」 | 按来源显示「返回项目库」或「返回地图」 |
| U4 | 项目详情 | 底部按钮只写「成果库」，容易误以为是全站成果库 | 改为「查看项目成果」 |
| U5 | 公开成果详情 | `<a>` 里套 `<button>`，键盘会聚焦两次 | `BaseButton` 增加 `href`，直接渲染为链接 |
| U6 | 用户中心 | 四张统计卡看起来能点，实际不能 | 通知卡进通知中心，其余进「我的项目」 |
| U7 | 项目管理 · 团队 | 招募开关没有说明，开了之后别人在哪申请不清楚；`MembersPanel` 的 `recruitmentError` / `memberLimitError` 两个 prop 和 `.members__error` 样式从未使用 | 接上原有未用的三条招募说明文案；删除死代码 |

![抽屉关闭按钮](assets/e2e-walkthrough/mobile-drawer-close.png)
![按来源返回](assets/e2e-walkthrough/detail-back-to-library.png)

巡检脚本 `scripts/inspect.mjs` 同时修正了两处误报：路由表允许写明预期落点（旧报名入口重定向到详情页属于设计行为）；认证页的就绪判断加上 `.auth-card`（平板/手机宽度下 h1 所在的 hero 区被隐藏，原判断一直超时）。

## 改动文件

- 后端：`ProjectMembershipController`、`ProjectMembershipService`、`OutcomeFileAccessService`、`AuthService`，新增 `support/email/SjtuEmail`，测试 `ProjectMembershipIntegrationTest`
- 新组件 `apps/portal/src/components/my-projects/outcomes/`：`OutcomeForm`、`OutcomeTypePicker`、`OutcomeFileDrop`、`OutcomeCardPreview`
- 改动：`OutcomesPanel`、`MembersPanel`、`MyProjectManage`、`MyProjects`、`ProjectDetail`、`AccountCenter`、`PublicResultDetail`、`ResultCard`、`ResultGalleryCard`、`PublicResults`、admin 的 `OutcomeReviewList`、`OutcomeReviewDetail`、`ProjectReviewDetail`；共享组件 `BaseButton`、`BaseDateRangePicker`（新增 `date/MonthPicker`）、`AppMenu`、`ActivityRegistrationPanel`
- 共享：`outcome-media.js`（类型图标表、摘要）、`markdown/render.js`（`markdownPlainText`）、`schema.js`（地点摘要）、`my-projects.js`（两个邀请接口）、图标 `video` / `text` / `upload`、中英 i18n
- 删除了确认无引用的 i18n 键：`outcome.saved`、`submitted`、`coverBatch`、`allCategories`、`choose`、`selected`、`badFile`，以及 `common.location.more`、`admin.outcomeReviewDetail.sourceUrl` / `viewSource`
- 巡检脚本 `scripts/inspect-outcomes.mjs` 按新表单就地更新。它原先的「管理分类」切换按钮已经不存在，本轮之前就会失败

## 验证

| 项目 | 结果 |
| --- | --- |
| `./mvnw clean test` | 186 项，全部通过（中途一次增量编译漏拷 Flyway 迁移文件，导致测试上下文起不来；clean 后正常，与代码无关） |
| `npm run build`（四个应用） | 通过，仍有原有的大 chunk 提示 |
| `node scripts/inspect-outcomes.mjs` | 通过 |
| `node scripts/inspect.mjs`（管理员账号，亮色，3 个视口） | 102 次检查全部无错误（第一轮的 11 次报错是脚本误报，已修正脚本） |
| 改动文件行数 | 本次改动的文件均在 750 行以内。工作区里已有的 `OutcomeIntegrationTest.java`（842 行）是本会话之前的未提交改动，本次没有碰，仍需拆分 |
| 浏览器复验 | 以上截图均来自改后的真实页面与真实数据 |

8080 后端已用本轮代码重启（`java -jar target/social-practice-backend-0.1.0-SNAPSHOT.jar`，日志在 `/tmp/e2e/backend-8080.log`）。重启时发现 8080 上的进程 PID 已和会话开始时不同，说明中途有人重启过；新进程不再挂在原来的终端里，需要停掉时用 `fuser -k 8080/tcp`，之后可照常在终端里 `./mvnw spring-boot:run`。前端 dev server 没有动过。
