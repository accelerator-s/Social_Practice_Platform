# 交互与流程问题审查汇总（2026-09-11）

本次审查以当前工作区为准，包含已有暂存改动，未修改业务实现。共发现 **38 项交互缺陷或缺失的流程功能**，另有 5 项需要确认的业务规则。后续浏览器巡检又发现 [12 项视觉与交互问题](visual-interaction-audit-2026-09-11.md)，累计记录 50 项。

本文主要依据源码判断，其中 UX-01、02、03、08 也已在浏览器中复现。其余条目尚未全部完成端到端验证，检查也未覆盖所有运行条件。

优先级分布：P1 13 项，P2 24 项，P3 1 项。P1 为丢失输入、错误状态、关键流程受阻或记录不可追溯；P2 为明显增加操作成本或误导用户；P3 为局部效率问题。

## 检查范围与方法

检查了四个应用的路由、核心页面、共享控件和数据层，以及账号、项目、成员、活动、成果、审核、通知、用户治理相关的后端服务。重点查看正常操作、失败恢复、异步返回、状态转换、权限变化和页面跳转。

另外用临时 Node 脚本验证了慢请求串项、失败后的加载状态、行程完整性、邀请邮箱清空时机、通知局部计数、无效替换文件和地图部分保存。这些逻辑验证没有写入真实业务数据。

## 问题索引

| 编号 | 级别 | 问题 |
| --- | --- | --- |
| UX-01 | P1 | 离开长表单时未保存内容会丢失，且没有提示 |
| UX-02 | P1 | 报名或退出请求完成后，会更新另一项活动 |
| UX-03 | P1 | 请求失败会造成空白页或无限加载，没有可恢复的失败状态 |
| UX-04 | P1 | 地图配置批量保存会部分成功，页面却无法解释结果 |
| UX-05 | P1 | 不完整行程能够通过申报校验进入审核 |
| UX-06 | P1 | 重新送审会让之前的审核记录和意见消失 |
| UX-07 | P1 | 项目结项与行程完成状态缺少实际操作流程 |
| UX-08 | P2 | 个人中心三项业务统计固定为 0 |
| UX-09 | P1 | 项目审核通过后没有材料更正或变更申请入口 |
| UX-10 | P2 | 误建草稿无法删除，误送审无法主动撤回 |
| UX-11 | P1 | 负责人无法处理事务时，项目无人能接手 |
| UX-12 | P1 | 成果作者退组后，无人能修改并重提被驳回的成果 |
| UX-13 | P1 | 注册与找回密码缺少验证码重发和邮箱纠错入口 |
| UX-14 | P2 | 登录或补资料后丢失原始访问目标 |
| UX-15 | P2 | 详情页返回目标与来源不符，列表筛选状态丢失 |
| UX-16 | P2 | 四步申报的完成标识和错误定位容易误导 |
| UX-17 | P2 | 通知未读数和“全部已读”按钮只考虑已加载的 50 条 |
| UX-18 | P2 | 通知不能定位到需要处理的具体事项 |
| UX-19 | P2 | 标记已读失败会阻断通知链接本身 |
| UX-20 | P2 | 负责人发出的邀请没有跟踪和撤销入口 |
| UX-21 | P2 | 用户提交的入组申请没有集中查询和撤回流程 |
| UX-22 | P2 | 项目满员后会关闭全部其他申请和邀请，且不通知用户 |
| UX-23 | P2 | 邀请请求尚未成功就清空邮箱，失败原因又被隐藏 |
| UX-24 | P2 | 移除成员、删除活动、撤销管理员均可一次误点生效 |
| UX-25 | P2 | 成员及报名审批等操作缺少请求中的禁用状态 |
| UX-26 | P2 | 驳回活动报名后，面板名额数量不会同步减少 |
| UX-27 | P2 | 报名重复索要已有身份资料，还允许与账号资料不一致 |
| UX-28 | P2 | 报名被驳回或取消后，用户侧状态和历史消失 |
| UX-29 | P1 | 项目下架后，仍有效的活动报名没有可用退出入口 |
| UX-30 | P2 | 已有报名时修改活动时间地点，不通知参与者 |
| UX-31 | P1 | 成果上传期间仍能重置表单，旧请求完成会清掉新输入 |
| UX-32 | P2 | 选择无效替换文件后，旧文件仍会被提交 |
| UX-33 | P2 | 工作台成果没有查看或下载入口 |
| UX-34 | P2 | 项目审核详情没有展示关键关联信息和已有驳回意见 |
| UX-35 | P2 | 项目库缺少搜索、筛选与分页 |
| UX-36 | P2 | 项目库为每个项目单独请求活动，且等全部完成才显示内容 |
| UX-37 | P2 | 弹窗缺少焦点约束和关闭后的焦点恢复 |
| UX-38 | P3 | 日期范围只能逐月翻，缺少直接输入和清除 |

## 逐项说明

### UX-01 · P1 · 离开长表单时未保存内容会丢失，且没有提示

编辑项目正文后点顶部导航、浏览器返回或刷新；或者在活动、成果表单尚未提交时切换管理标签。重新回来，未保存输入消失。

依据：申报只在 goStep/onBack 中保存，没有离开守卫、刷新保护或草稿恢复；管理页通过 v-if 销毁活动、成果面板。申报页也没有明确的“保存草稿”按钮和保存时间。 [MyProjectEdit.vue:313](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectEdit.vue:313)；[MyProjectManage.vue:58](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectManage.vue:58)。

建议：统一检测未保存的修改，显示保存状态；在路由离开、刷新和标签切换时保留草稿。

### UX-02 · P1 · 报名或退出请求完成后，会更新另一项活动

对活动 A 报名或退出，在请求返回前点击左侧活动 B。A 的请求结果会被写到 B 的报名状态或人数上，A 的页面状态仍可能保持原状。

依据：左侧活动按钮请求中仍可点击；ActivityForm 的 registered 事件不携带 activityId；onRegistered 和 cancelCurrentRegistration 在返回后使用可变的 this.current。已用延迟 Promise 复现退出串项，并核实报名回调无目标 ID。 [ProjectApplication.vue:190](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-application/ProjectApplication.vue:190)；[ActivityForm.vue:86](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/activities/ActivityForm.vue:86)。

建议：请求开始时固定 activityId，事件返回同一 ID，按 ID 更新列表；明确请求尚未结束时能否切换活动，以及切换后的状态处理。

### UX-03 · P1 · 请求失败会造成空白页或无限加载，没有可恢复的失败状态

项目详情、报名页遇到 404/断网时可能只剩空白；项目库、我的项目、成果详情和多个审核页面请求失败后一直显示加载。首次路由校验遇到非 401 错误还可能直接取消导航，没有可见说明。

依据：ProjectDetail 根节点依赖 location 且 load 无 catch；ProjectApplication 的加载提示被包在 v-if="location" 内；其他多处只在 await 成功后把 loading 置 false。路由守卫 catch 直接 next(false)。审核详情无限加载已用失败 Promise 复现。 [ProjectDetail.vue:187](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-detail/ProjectDetail.vue:187)；[ProjectApplication.vue:141](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-application/ProjectApplication.vue:141)；[ProjectLibrary.vue:38](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-library/ProjectLibrary.vue:38)；[ProjectReviewDetail.vue:187](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/admin/src/pages/project-review/ProjectReviewDetail.vue:187)；[guards.js:53](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/router/guards.js:53)。

建议：每页区分 loading/error/empty/success 状态，在 finally 中结束加载并提供重试；主数据与辅助数据分开加载和处理错误。

### UX-04 · P1 · 地图配置批量保存会部分成功，页面却无法解释结果

修改多个项目展示信息后保存，其中一个接口失败：部分项目已生效，部分未生效，页面没有失败列表或可靠的完成反馈。再点击保存会重发全部项目。

依据：save 对全部 projects 使用 Promise.all，独立接口分别提交；没有 catch、保存中状态、修改项识别或单项结果。用 A 成功、B 失败的模拟接口复现了部分提交。 [MapConfig.vue:109](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/admin/src/pages/map-config/MapConfig.vue:109)。

建议：按修改项保存并展示逐项结果，失败项保留待重试；若要求全部成功或全部失败，增加批量事务接口。

### UX-05 · P1 · 不完整行程能够通过申报校验进入审核

填一条完整行程，再加一条只有关联地点、没有阶段名和日期的行程，仍可通过编辑页提交校验。管理页的直接送审入口也不会执行编辑页校验。

依据：incompleteStepIndex 对标题和日期使用 some，只要求一行完整；后端 requireComplete 仅检查行程非空和地点关联，不检查每行名称、日期完整性及先后顺序；schedule 是 List<Object>。已验证这一前端反例。 [MyProjectEdit.vue:351](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectEdit.vue:351)；[WorkspaceProjectService.java:268](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/WorkspaceProjectService.java:268)；[ProjectSaveRequest.java:32](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/dto/ProjectSaveRequest.java:32)。

建议：用结构化行程 DTO 逐行校验，草稿允许未填完，送审严格检查并返回具体错误行。

### UX-06 · P1 · 重新送审会让之前的审核记录和意见消失

项目或成果被驳回后重新提交，“审核记录”中之前那次驳回不再出现；后续通过后只能看到最后一次结果，无法对照整改过程。

依据：重提清空 reviewedAt/reviewerId/reviewNote；审核记录直接读取项目、成果当前行，并只筛选已裁决状态，没有独立审核轮次记录。通用审计日志仍可能保留操作事件，但该接口不能还原历次意见和材料。 [WorkspaceProjectService.java:261](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/WorkspaceProjectService.java:261)；[WorkspaceOutcomeService.java:95](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/service/WorkspaceOutcomeService.java:95)；[AdminReviewRecordService.java:52](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/service/AdminReviewRecordService.java:52)。

建议：按审核轮次保存不可覆盖的裁决、意见和材料版本，记录页读取审核事件。

### UX-07 · P1 · 项目结项与行程完成状态缺少实际操作流程

实践已经结束，负责人无法把项目结项，也无法把行程标记完成；新建项目长期保持进行中，相关统计无法反映实际进展。

依据：存在 ProjectStage.COMPLETED，但当前主源码只在创建时写 ONGOING，没有结项接口或页面操作；ScheduleForm 创建 done:false，SchedulePanel 只读展示，无运行期更新入口。 [ProjectStage.java:5](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/domain/ProjectStage.java:5)；[WorkspaceProjectService.java:166](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/WorkspaceProjectService.java:166)；[SchedulePanel.vue:9](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/SchedulePanel.vue:9)。

建议：增加完成行程、申请结项及必要校验，明确结项后的招募和活动规则。

### UX-08 · P2 · 个人中心三项业务统计固定为 0

已经参加活动、加入项目或提交成果，个人中心仍显示相关数量为 0，与工作台不一致。

依据：AccountService.stats 直接返回 new AccountStatsResponse(0, 0, 0, unreadCount)。 [AccountService.java:72](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/account/service/AccountService.java:72)；[AccountCenter.vue:173](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/account-center/AccountCenter.vue:173)。

建议：从真实报名、成员关系和成果记录聚合，并明确各状态是否计数。

### UX-09 · P1 · 项目审核通过后没有材料更正或变更申请入口

获批后发现日期、地点或正文有误，负责人不能修正；下架也不会恢复可编辑状态。管理员的地图展示覆盖不能替代原申报材料变更。

依据：前后端均只允许 draft/rejected 编辑，approved 被拒绝；现有控制器没有发布后修订或重新开启申报入口。当前缺少这项功能，具体变更审批规则仍需业务方确定。 [MyProjectEdit.vue:153](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectEdit.vue:153)；[WorkspaceProjectService.java:229](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/WorkspaceProjectService.java:229)。

建议：增加变更申请；审核期间保留已发布版本，新版本通过后再替换。

### UX-10 · P2 · 误建草稿无法删除，误送审无法主动撤回

只输入名称就创建了一个不需要的草稿，或提交后马上发现错误，用户只能留下草稿或等待管理员驳回。

依据：工作台项目接口只有查询、创建、修改、上传和 submit，没有删除草稿、撤回送审动作，页面也没有相应入口。 [WorkspaceProjectController.java:27](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/controller/WorkspaceProjectController.java:27)；[MyProjectManage.vue:230](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectManage.vue:230)。

建议：补充受状态约束的草稿删除和撤回送审，并说明保留记录的规则。

### UX-11 · P1 · 负责人无法处理事务时，项目无人能接手

负责人账号被禁用或长期无法处理事务，成员申请、退组审批、活动维护无人能接手，成员也无法自己完成退出。

依据：管理操作严格 requireOwner；负责人不可退出；当前项目接口没有负责人转交或管理员接管。账号禁用流程没有项目交接动作。 [ProjectAccessService.java:29](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectAccessService.java:29)；[ProjectMembershipService.java:309](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectMembershipService.java:309)；[SuperadminUserService.java:104](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/superadmin/service/SuperadminUserService.java:104)。

建议：增加负责人移交和管理员接管；禁用负责人前展示受影响项目并安排接手。

### UX-12 · P1 · 成果作者退组后，无人能修改并重提被驳回的成果

成员提交成果后退出或被移除，成果随后被驳回。原作者已无项目参与权限，负责人又不是提交人，双方都不能修订这条成果。

依据：resubmit 同时要求仍为项目参与者和原 submitter；canResubmit 也只给原提交人。未提供移交成果责任人的入口。 [WorkspaceOutcomeService.java:67](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/service/WorkspaceOutcomeService.java:67)；[WorkspaceOutcomeResponse.java:18](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/dto/WorkspaceOutcomeResponse.java:18)。

建议：明确退组前待审成果交接，允许受控移交或保留作者对既有成果的整改权限。

### UX-13 · P1 · 注册与找回密码缺少验证码重发和邮箱纠错入口

验证码未收到、过期或邮箱填错后，验证阶段没有重发或返回修改邮箱按钮；注册通常只能刷新重填，找回密码还把旧 flowCode 恢复到地址 hash 中。

依据：AuthRegister 的 verify 阶段仅验证；AuthReset 的 reset 阶段仅重置和返回登录，没有回到 request 或重发动作。注册后端虽然能给未验证账号重发，但前端没有对应操作。 [AuthRegister.vue:217](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/unauth/src/pages/auth-register/AuthRegister.vue:217)；[AuthReset.vue:201](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/unauth/src/pages/auth-reset/AuthReset.vue:201)；[AuthService.java:101](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/auth/service/AuthService.java:101)。

建议：提供重发、倒计时、修改邮箱和失效流程重启；验证成功后给明确结果。

### UX-14 · P2 · 登录或补资料后丢失原始访问目标

打开项目详情、活动报名或成果链接，被要求登录或补资料；完成后统一回首页，需要重新找项目和活动。会话过期后的跳转也一样。

依据：登录跳转不携带 returnTo；AuthLogin 和资料补全页固定跳 portalHome。 [http-client.js:18](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/data/http-client.js:18)；[AuthLogin.vue:141](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/unauth/src/pages/auth-login/AuthLogin.vue:141)；[AccountProfileEdit.vue:139](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/account-profile-edit/AccountProfileEdit.vue:139)。

建议：保存同源、允许范围内的原始目标，登录和资料补全完成后继续原流程。

### UX-15 · P2 · 详情页返回目标与来源不符，列表筛选状态丢失

从项目库进入详情，页内返回按钮却带去地图；从按项目筛选的成果列表进入详情再返回，筛选、项目选择和页码被重置；从管理页进入报名，返回也固定去公开项目详情。

依据：多个 BaseBackLink 写死目标；PublicResults 的视图、筛选、项目和页码仅存在组件 data 中，没有 URL 或持久化恢复。 [ProjectDetail.vue:3](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-detail/ProjectDetail.vue:3)；[PublicResults.vue:163](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/public-results/PublicResults.vue:163)；[ProjectApplication.vue:3](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-application/ProjectApplication.vue:3)。

建议：记录来源与查询状态，让返回恢复原列表、筛选和位置。

### UX-16 · P2 · 四步申报的完成标识和错误定位容易误导

直接跳到第四步时，前面未填完整的步骤也被打勾；提交提示第一步缺内容，却停留在第四步，字段错误显示在隐藏表单里；手动切回时 fieldErrors 又被清空。

依据：步骤完成只按 i < stepIndex 判断；缺项时只写错误而不定位；goStep 成功后无条件清空字段错误。 [MyProjectEdit.vue:35](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectEdit.vue:35)；[MyProjectEdit.vue:399](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectEdit.vue:399)。

建议：按实际完整性显示步骤状态；提交失败定位第一个错误步骤、字段并保留错误。

### UX-17 · P2 · 通知未读数和“全部已读”按钮只考虑已加载的 50 条

最新 50 条都已读，但更早仍有未读通知，页面不显示“全部已读”；有 100 条未读时，按钮可能只显示 50，但操作实际清掉全部。

依据：通知接口分页，而 unreadCount 只计算 this.list；按钮 v-if 依赖这个局部计数。已核实局部计数实现。 [NotificationCenter.vue:131](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/notification-center/NotificationCenter.vue:131)；[account.js:143](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/data/account.js:143)。

建议：使用服务端全局未读数驱动计数及按钮，标记后同步刷新。

### UX-18 · P2 · 通知不能定位到需要处理的具体事项

负责人点“收到入组申请”只进我的项目列表；点“成果被驳回”或“活动审核结果”进项目默认行程标签，仍需自己找对应成员、活动或成果。

依据：所有 membership 模板统一跳项目列表，其余 project 资源统一跳项目管理；通知没有足够的活动/成果目标，管理页 tab 默认 schedule 且不读取定位参数。 [NotificationCenter.vue:207](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/notification-center/NotificationCenter.vue:207)；[MyProjectManage.vue:158](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectManage.vue:158)；[AdminOutcomeReviewService.java:120](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/service/AdminOutcomeReviewService.java:120)。

建议：为各类通知保存具体资源 ID 和任务目标，直接定位相应标签与记录。

### UX-19 · P2 · 标记已读失败会阻断通知链接本身

网络波动导致 read 接口失败，即使目标项目可以读取，点击通知仍无法打开目标内容。

依据：openNotification 必须先 await markRead 成功，否则直接 return。 [NotificationCenter.vue:205](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/notification-center/NotificationCenter.vue:205)。

建议：导航与已读写入解耦；允许打开内容，标记失败单独提示或重试。

### UX-20 · P2 · 负责人发出的邀请没有跟踪和撤销入口

发出邀请后，负责人看不到完整“已发送、待接受”的列表，不能确认是否仍有效，也不能撤销误邀；重复邀请时只会遇到冲突。

依据：成员面板仅展示有效成员与 APPLICATION 待办；invitations 接口只查当前收件人的 INVITATION，没有发件人邀请列表或撤销接口。 [MembersPanel.vue:77](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/MembersPanel.vue:77)；[ProjectMembershipService.java:210](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectMembershipService.java:210)。

建议：增加已发邀请状态列表和撤销动作，显示受邀人、邀请时间和失效原因。

### UX-21 · P2 · 用户提交的入组申请没有集中查询和撤回流程

申请多个项目后，申请人无法在我的项目里找到待审申请列表，只能逐个回公开详情查状态；改主意也无法撤回。

依据：我的项目只读取已参与项目、统计和收到的邀请；待审申请列表接口属于负责人；没有申请人列表和取消申请接口。 [MyProjects.vue:140](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjects.vue:140)；[ProjectAccessService.java:62](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectAccessService.java:62)；[ProjectMembershipController.java:35](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/controller/ProjectMembershipController.java:35)。

建议：增加“我的申请”，支持待审、通过、驳回、关闭等状态及待审撤回。

### UX-22 · P2 · 项目满员后会关闭全部其他申请和邀请，且不通知用户

最后一个名额被接受或容量降到现有人数后，其他用户的待办邀请消失；名额后来释放也不会自动恢复，用户不知道要重新申请。

依据：activate/setMemberLimit 调用批量 closePendingForFullProject，覆盖所有 PENDING 类型；该批量关闭没有给受影响用户创建通知。 [ProjectMembershipService.java:430](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectMembershipService.java:430)；[ProjectMembershipRepository.java:77](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/repository/ProjectMembershipRepository.java:77)。

建议：关闭时告知原因并保留可查询记录；名额释放后明确重新申请或候补规则。

### UX-23 · P2 · 邀请请求尚未成功就清空邮箱，失败原因又被隐藏

输入邮箱发邀请，接口因账号不存在、已有关系或网络失败报错；邮箱已经清空，页面只显示通用操作失败，需要重输且不知道如何修正。

依据：submitInvitation 发出事件后立即清空输入；runMemberAction 抛弃 e.message；成功时也没有明确反馈。已验证邮箱清空的时机。 [MembersPanel.vue:216](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/MembersPanel.vue:216)；[MyProjectManage.vue:304](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectManage.vue:304)。

建议：等父组件成功回调后再清空，保留失败输入，说明失败原因，并在成功后给出提示。

### UX-24 · P2 · 移除成员、删除活动、撤销管理员均可一次误点生效

误点移除成员会结束成员关系并取消未结束活动的有效报名；无有效报名的活动可被立即删除；管理员身份也可直接撤销，均没有事前说明或撤销机会。

依据：对应点击直接调用写接口。成员移除的后端副作用包括 cancelUnfinishedRegistrations，而前端没有确认。 [MembersPanel.vue:141](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/MembersPanel.vue:141)；[ActivitiesPanel.vue:363](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/ActivitiesPanel.vue:363)；[AdminManagement.vue:98](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/superadmin/src/pages/users/AdminManagement.vue:98)；[ProjectMembershipService.java:371](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectMembershipService.java:371)。

建议：对这类有连带后果的操作显示操作对象和影响，请用户确认，或允许在短时间内撤销。

### UX-25 · P2 · 成员及报名审批等操作缺少请求中的禁用状态

慢网络下连点同意、拒绝、接受邀请、退组或送审，可能重复发请求，第一次成功后第二次又报“已处理”，用户无法判断最终结果。

依据：MembersPanel、ActivitiesPanel 审批按钮未绑定行级 loading；MyProjects.handleInvitation 和管理页部分动作也没有忙碌状态。后端部分状态校验能阻止重复写入，但不能解决前端反馈冲突。 [ActivitiesPanel.vue:122](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/ActivitiesPanel.vue:122)；[MyProjects.vue:149](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjects.vue:149)；[MyProjectManage.vue:230](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectManage.vue:230)。

建议：以动作目标 ID 管理 pending 状态，禁用互斥动作，成功后使用服务端结果更新。

### UX-26 · P2 · 驳回活动报名后，面板名额数量不会同步减少

容量为 1 的活动已有一个待审申请，负责人驳回后列表状态变成驳回，但活动仍显示已报名 1 人，报名按钮可能继续显示满员，直到重新加载。

依据：onDecide 只改 project.applications 中的 status；ActivitiesPanel.activities 是独立加载的数据，没有监听审批结果，也没有更新 enrolled。 [MyProjectManage.vue:239](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/my-projects/MyProjectManage.vue:239)；[ActivitiesPanel.vue:251](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/ActivitiesPanel.vue:251)。

建议：审批响应返回最新名额信息，或局部重新加载对应活动。

### UX-27 · P2 · 报名重复索要已有身份资料，还允许与账号资料不一致

已完成姓名、学号、电话资料的用户，每报名一个活动都要重新填写；填入另一个姓名或学号也会被作为该账号的报名信息展示给负责人。

依据：ActivityForm.initForm 全部置空；RegistrationService 只对请求字段做空值和长度校验，未从当前账号读取或对照姓名、学号。报名资格校验账号，但审批显示请求中的身份字段。 [ActivityForm.vue:52](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/activities/ActivityForm.vue:52)；[RegistrationService.java:56](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/activity/service/RegistrationService.java:56)。

建议：姓名和学号采用可信账号资料，联系方式默认填充并允许有说明的修改。

### UX-28 · P2 · 报名被驳回或取消后，用户侧状态和历史消失

活动报名被驳回，重新进入详情看起来像从未报过；再次报名覆盖旧记录。用户无法集中查看自己的报名历史和历次处理结果。

依据：ActivityCatalogService 只查询 PENDING/APPROVED 作为 registrationStatus；register 复用原有行并清空决定信息；当前页面和路由没有个人报名历史入口。 [ActivityCatalogService.java:141](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/activity/service/ActivityCatalogService.java:141)；[RegistrationService.java:104](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/activity/service/RegistrationService.java:104)。

建议：返回当前完整状态，保留申请轮次和处理时间，提供个人报名列表。

### UX-29 · P1 · 项目下架后，仍有效的活动报名没有可用退出入口

成员已报名一个尚未结束的活动，项目随后下架。公开详情和报名页读不到项目，工作台的“查看报名”也被禁用，因此无法退出。

依据：公开读取要求 ONLINE；ActivitiesPanel.canOpenRegistration 对 offline 直接 false，即使已有有效报名；后端 cancel 本身没有要求项目上架，功能只是前端不可达。 [ActivitiesPanel.vue:254](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/ActivitiesPanel.vue:254)；[RegistrationService.java:123](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/activity/service/RegistrationService.java:123)。

建议：在工作台直接查看、取消本人已有报名，将“允许新报名”与“管理既有报名”区分。

### UX-30 · P2 · 已有报名时修改活动时间地点，不通知参与者

负责人把已有人报名的活动改期或改地点，用户仍可能按原安排参加，因为没有变更提醒，也没有新旧信息对照。

依据：WorkspaceActivityService.update 允许直接覆盖日期、地点等字段，只校验容量不低于占用；通知仅在报名审批时创建。 [WorkspaceActivityService.java:87](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/activity/service/WorkspaceActivityService.java:87)。

建议：关键字段变更前展示受影响人数，保存后通知有效报名者，必要时要求再次确认参加。

### UX-31 · P1 · 成果上传期间仍能重置表单，旧请求完成会清掉新输入

上传较大文件时点击顶部“提交成果”或另一条成果的“重新提交”，当前表单可被关闭或重置。旧上传仍继续，完成回调随后关闭当前表单，新输入也可能被清掉。

依据：底部取消按钮禁用了 submitting，但顶部 toggleForm 和列表 startResubmit 没有禁用或方法守卫；done 回调无条件 closeForm。 [OutcomesPanel.vue:213](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/OutcomesPanel.vue:213)；[OutcomesPanel.vue:319](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/OutcomesPanel.vue:319)。

建议：上传中锁定所有表单切换入口，或让任务独立管理并只更新对应表单版本，提供明确取消上传机制。

### UX-32 · P2 · 选择无效替换文件后，旧文件仍会被提交

先选一个有效成果文件，再选择错误格式或超限文件，页面提示错误，但表单内旧 resourceFile 仍在；直接提交会上传旧文件。封面选择也有类似保留旧值的行为。

依据：onResourceChange 的无效分支清空原生 input，却不清 form.resourceFile；onSubmit 又先清空 formError。已验证旧文件引用仍被保留。 [OutcomesPanel.vue:255](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/OutcomesPanel.vue:255)；[OutcomesPanel.vue:307](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/OutcomesPanel.vue:307)。

建议：无效替换后明确提示“仍使用旧文件”，或同步清空旧选择并阻止提交，确保页面显示的文件与实际提交的文件一致。

### UX-33 · P2 · 工作台成果没有查看或下载入口

成果提交后，成员或负责人只能看到标题、文件名、状态和意见，不能在工作台点开确认上传内容；待审、被驳回成果又不在公开成果库。

依据：WorkspaceOutcomeResponse 已返回 url，但 OutcomesPanel 列表不使用它，只提供重新提交按钮。后端对作者、负责人和管理员实际上提供文件读取权限。 [OutcomesPanel.vue:95](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/components/my-projects/manage/OutcomesPanel.vue:95)；[OutcomeFileAccessService.java:72](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/service/OutcomeFileAccessService.java:72)。

建议：按文件读取权限提供预览/下载和成果详情入口。

### UX-34 · P2 · 项目审核详情没有展示关键关联信息和已有驳回意见

申报要求每条行程绑定地点，但审核员在行程区只看到阶段名和日期，无法知道是哪一个地点；重新打开已驳回项目详情也看不到该页的原审核意见。

依据：行程模板不渲染 s.locations；项目审核详情没有 project.reviewNote 的只读区域，非 pending 时仅显示已审核提示。 [ProjectReviewDetail.vue:62](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/admin/src/pages/project-review/ProjectReviewDetail.vue:62)；[ProjectReviewDetail.vue:92](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/admin/src/pages/project-review/ProjectReviewDetail.vue:92)。

建议：显示每条行程的关联地点，并提供当前及历次裁决意见。

### UX-35 · P2 · 项目库缺少搜索、筛选与分页

用户想按名称、地区、类别或招募状态找项目，只能从整页卡片逐个浏览。项目越多，查找越费时。

依据：ProjectLibrary 直接 v-for locations，全页没有搜索筛选控件、分页或渐进加载。 [ProjectLibrary.vue:12](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-library/ProjectLibrary.vue:12)。

建议：增加名称搜索和关键筛选，结合服务端分页或增量加载。

### UX-36 · P2 · 项目库为每个项目单独请求活动，且等全部完成才显示内容

项目库有 N 个项目时，先等项目列表再并发 N 个活动请求；任一活动请求失败，已经获取的项目卡片也无法显示。

依据：fetchAllActivities(ids) 对每个 ID 调 fetchActivities 并 Promise.all；ProjectLibrary 在全部活动加载成功后才赋值 locations 和结束 loading，已有全量 /activities 接口却未在此利用。 [api.js:38](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/data/api.js:38)；[ProjectLibrary.vue:38](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/pages/project-library/ProjectLibrary.vue:38)。

建议：使用批量活动摘要或已有全量接口；项目卡片先显示，活动摘要独立加载和失败处理。

### UX-37 · P2 · 弹窗缺少焦点约束和关闭后的焦点恢复

键盘打开审核或禁用确认弹窗后，连续 Tab 可以移到背景页面；关闭弹窗后焦点没有回到触发按钮，键盘用户容易失去位置。

依据：BaseDialog 仅打开时 panel.focus 和锁 body 滚动，没有 focus trap、背景 inert 或保存/恢复触发元素；标题也未用 aria-labelledby 绑定。 [BaseDialog.vue:62](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/components/ui/BaseDialog.vue:62)；[BaseDialog.vue:64](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/components/ui/BaseDialog.vue:64)。

建议：补充弹窗焦点循环、背景交互隔离、标题关联和关闭焦点恢复。此项为源码确认，尚未做真实浏览器键盘验证。

### UX-38 · P3 · 日期范围只能逐月翻，缺少直接输入和清除

填写较远年份的实践计划，必须反复翻月；已选日期想清空，没有清除按钮，往往只能删掉整条行程重填。

依据：BaseDateRangePicker 只提供前后一个月与日期按钮，字段本身是 button，没有年月快速选择、文本输入或清除动作。 [BaseDateRangePicker.vue:151](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/shared/components/ui/form/BaseDateRangePicker.vue:151)。

建议：增加年月跳转、直接输入与清除，保留两次点选的快捷方式。

## 待确认的业务规则（不计入缺陷数量）

1. **“公开”内容是否应允许未登录访问。** README 写面向公众，地图有 public API，但门户首页、项目库、成果库路由均 requiresAuth。当前实现确实要求登录，是否允许游客访问仍需确认产品定位。 [index.js:17](/home/accelerator-s/桌面/project/Social_Practice_Platform/frontend/apps/portal/src/router/index.js:17)。

2. **活动报名截止应取开始时间、结束时间还是独立截止时间。** 当前取 endDate 或 startDate，并在日期过去后才截止，多日活动开始后仍可报名，且没有日内截止时间。若业务允许中途加入，这不算错误。 [RegistrationService.java:75](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/activity/service/RegistrationService.java:75)。

3. **下架是只隐藏展示，还是同时暂停项目运营。** 当前公开报名被阻断，但负责人仍可维护活动、邀请成员，受邀者也能接受邀请；这些操作主要检查 approved。需要明确下架后允许哪些操作。UX-29 中已有报名无法退出，是后端支持取消、前端却没有可用入口的问题。 [ProjectMembershipService.java:219](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/ProjectMembershipService.java:219)。

4. **管理员是否允许审核自己的项目或成果。** 管理员同时拥有创建和审核权限，审核服务没有排除 owner/submitter 与 reviewer 相同的情况。是否要求审核回避尚未确定；若有要求，需要补充校验。 [PermissionCatalog.java:12](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/support/security/PermissionCatalog.java:12)；[AdminProjectReviewService.java:92](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/project/service/AdminProjectReviewService.java:92)。

5. **成果发布后的更正、撤下及待审撤回规则。** 当前仅 rejected 可以原位重提，pending 没有作者撤回入口，approved 没有更正或独立下架流程。若需要处理上传错误或撤稿，应增加相应操作，并明确谁能操作、记录如何保留。 [WorkspaceOutcomeService.java:86](/home/accelerator-s/桌面/project/Social_Practice_Platform/backend/src/main/java/com/sjtu/outcome/service/WorkspaceOutcomeService.java:86)。

## 修复顺序与验收场景

建议先修 UX-01～06、UX-11～13、UX-29、UX-31，解决输入丢失、异步串项、失败后无法恢复、审核记录丢失和流程无法继续的问题。然后完善状态流转及通知跳转，最后改进查找和控件操作。

- 长表单：填写后分别走返回、顶部导航、刷新、标签切换；用户必须能保存或明确放弃。
- 异步操作：延迟 A 请求并切到 B，返回只允许修改 A；失败后可恢复且不丢输入。
- 审核：驳回、修改、重提、通过，每轮材料和意见始终可查；每条行程必须完整。
- 成员及成果：负责人禁用、成员退组、满员关闭邀请、作者退组后成果被驳回，都应有对应的后续操作。
- 通知：超过 50 条且旧页有未读，计数和全部已读仍正确；点击直达事项，已读接口故障不阻断查看。
- 下架：新报名与已有报名的管理应明确区分，成员仍能处理本人有效报名。

## 验证结果

- 前端：`npm run build`，portal / unauth / admin / superadmin 四个应用均构建通过；构建仍有大 chunk 提示，实际性能影响尚未确认。
- 后端：`./mvnw -o test`，首次在沙箱内因本地 socket 不被允许导致 Tomcat 启动失败；在允许本地端口的环境重跑，**160 项测试全部通过，0 失败、0 错误、0 跳过**。
- 定向逻辑验证：执行临时脚本 `/tmp/social-practice-audit-repro.cjs`，8 项检查均确认相应实现行为。脚本调用真实组件方法，使用模拟依赖，未经过浏览器；没有增加仓库测试文件。
- 浏览器巡检补充：最初受服务未启动及沙箱限制未完成；环境调整后已使用本机 Playwright 1.60.0 / Chromium 148 跑完 46 个路由样本、3 个视口、2 个主题的 276 次巡检，271 次未报脚本/接口/导航错误，5 次存在超时。另完成 16 次手机展开状态检查；详细覆盖、截图、超时及限制见 [补充报告](visual-interaction-audit-2026-09-11.md)。全量验收尚未通过。
- 浏览器业务复现：真实登录后，在 H2 测试库验证 UX-01 正文刷新丢失、UX-02 报名响应串项、UX-03 详情接口 503 后空白、UX-08 账号统计与测试数据不符。串项通过延迟真实报名响应触发，503 通过浏览器请求拦截注入。其他条目仍以各自注明的源码/逻辑证据为准。
- 巡检工具调整：同步门户登录要求，使用统一 5173 入口，检查最终路径并记录失败接口；加入设备/主题筛选和分次输出目录，保留历史结果。环境启动方式，以及首次误连已有库后自动清理记录的情况，见 [环境记录](browser-inspection-environment.md)。
- 源码行数检查：本次扫描 `frontend/apps`、`frontend/shared`、`backend/src` 的 Vue/JS/Java/CSS 文件，没有超过 750 行的文件。
- 现有测试通过，但未覆盖本文所有问题。

临时复现脚本和日志位于 `/tmp/social-practice-audit-*` 与 `/tmp/social-practice-e2e-*`；精选浏览器证据保存在 `docs/reviews/assets/visual-audit/`。新增审查文档，并调整了前端 Playwright 开发依赖及已有巡检脚本；已有业务源码和暂存改动均保留。
