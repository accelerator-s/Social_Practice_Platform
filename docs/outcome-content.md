# 成果分类与多媒体内容

项目管理的“成果”页沿用“活动”页的内联表单、列表卡片和底部新增入口，以及全站表单组件、主题变量。中英文、手机布局和深色主题均有对应支持。

项目负责人可以创建、修改和删除项目内分类，每个分类包含名称及说明；也可以调整已有成果的分类。删除分类不会删除成果。项目成员可以选择分类并提交内容。分类属于各自项目，接口拒绝跨项目引用。分类文字作为纯文本显示，修改分类不改变成果审核状态。

成果支持以下内容：

| 类型 | 提交 | 展示 |
| --- | --- | --- |
| 图片 | PNG / JPEG，每个 10MB 以内 | 图片卡片、完整图片 |
| 视频 | MP4，每个 100MB 以内 | 原生视频播放器 |
| 文档 | PDF / DOC / DOCX，每个 20MB 以内 | PDF.js 分页及缩放；Word 正文预览、原文件下载 |
| 文字 | 最多 100000 字符的 Markdown，带排版工具栏及预览 | 禁用原始 HTML 的排版正文 |
| 新闻 / 网站 | HTTP(S) 链接、标题、说明、可选封面 | 链接卡片、按需加载的隔离网页预览 |

同类型文件可以批量提交，每批 1–20 个、合计不超过 100MB。每个文件生成独立成果，多文件以文件名作为标题。批量提交共用分类和说明，不附加封面。整个批次采用同一事务，任何一个文件失败都会回滚本批数据并清理已写入文件。提交成功后仍须审核；驳回后可修改内容或类型重新提交。

项目成果页及公开成果库的“按项目查看”按分类分组，并显示分类说明。审核详情、管理页及公开详情复用媒体预览组件。Word 正文预览不保留图片和表格版式，完整内容须下载原文件。网站预览不允许脚本、表单、弹窗或顶层跳转；对方禁止嵌入、依赖脚本或采用 HTTP 时可能无法显示，可使用原网页入口。

## API 与数据库

保留原有 multipart 提交和重新提交接口，`outcome` JSON 新增 `categoryId`、`content`、`url`，新增 `text`、`link` 类型，`article` 扩展为 PDF / Word 文件。

- `POST /api/workspace/projects/{projectId}/outcomes/batch`：multipart `outcome` 加多个 `resources`，返回成果数组。
- `GET /api/workspace/projects/{projectId}/outcome-categories`：项目参与者读取分类。
- `POST /api/workspace/projects/{projectId}/outcome-categories`：负责人创建分类，JSON `{name, description}`。
- `PUT /api/workspace/projects/{projectId}/outcome-categories/{id}`：负责人修改分类。
- `DELETE /api/workspace/projects/{projectId}/outcome-categories/{id}`：负责人删除分类，返回 `{deleted: true}`。
- `PUT /api/workspace/projects/{projectId}/outcome-categories/assign/{outcomeId}`：负责人调整成果分类，JSON `{categoryId}`，`null` 表示未分类。

V28 迁移创建 `outcome_categories`，为 `outcomes` 增加 `category_id`、`content`、`document_text`。已有成果默认未分类。后端启动时 Flyway 自动应用迁移。前后端应同时更新；运行中的旧后端需要重启。

## 版本、草稿与成果检索（V30）

工作台选择“成果 → 预览 → 版本与审核记录”，审核员也可在成果审核详情中查看版本。提交时写入不可变内容快照，管理分类时不产生新版本。旧成果从升级时的内容建立 V1，早期已经覆盖的附件无法复原。V29 的 `review_history` 仍是审核结论来源，按 `kind=outcome`、成果 ID 和版本号关联。旧记录只有与当前成果的审核时间、状态和标题一致时才关联到 V1，其余仍在原审核记录页保留。

- `GET /api/outcomes/{id}/versions` 返回时间线，`/{revision}` 返回该版内容，在版本路径后追加 `/resource` 或 `/cover` 可读取历史附件。只允许当前项目参与者或管理员访问，当前成果公开也不公开历史。
- `POST /api/workspace/projects/{projectId}/outcomes/{id}/versions/{revision}/restore?expected=当前版本号` 仅允许被驳回成果的原提交人恢复较早版本。恢复保留当前分类，生成待审新版本，不会覆盖旧记录。重提和审核时前端同样传递 `expected`，过期操作返回 409。
- 每次替换附件使用新存储名，旧版本继续引用旧私有文件。相同文件恢复时不重复复制。备份时需包含数据库和私有目录，不能仅按当前成果行清理历史文件。
- 表单修改后约 450 毫秒自动保存到浏览器 IndexedDB，包含附件和封面。每个账号和项目有一份新建草稿，每次驳回的成果按版本单独保存。回到同一浏览器及站点打开表单即可恢复或删除，成功提交后清除对应草稿。浏览器空间不足时显示失败提示。
- `GET /api/results/search?q=&type=all&page=1&size=6&sort=newest` 可附加 `projectId`，按标题、说明、分类名或项目名搜索。页码从 1 开始，每页最多 60 条，支持 newest / oldest。返回 items、total、page、size，列表正文只取前 200 字符，详情仍走原接口。旧版列表和项目详情接口保持原约定。

## 上传与渲染边界

- 文件放在公共目录之外，使用随机存储名；访问继续检查登录状态、审核状态、项目上下架状态和所有者/管理员权限。
- 图片沿用解码、限尺寸和重编码管线。文件大小使用流式计数校验，不信任浏览器提供的 MIME。
- Word 使用 Apache POI 解析。DOC 检查 OLE 结构，DOCX 校验 ZIP 内容、条目数量与解压总量；拒绝宏、嵌入对象和非 HTTP(S) 的外部关系。单份提取正文最多 100000 字符，文档解析并发限制为 2。
- PDF 使用 Apache PDFBox 校验结构，拒绝加密文档、脚本、自动动作、嵌入文件等主动内容，最多 2000 页。浏览器仅通过 PDF.js Worker 渲染画布，不启用 XFA、脚本或动态求值；单页画布面积和尺寸有限制。
- PDF / Word 原文件强制下载。文件响应包含 `nosniff`、CSP sandbox、禁止缓存和无 referrer 策略。MP4 继续校验文件头，不进行完整转码。
- 文字复用 `markdown-it` 的 `html: false` 渲染方式；本次升级到 14.3.2，修复旧版本链接识别的性能漏洞。分类、标题、说明和 Word 提取内容通过 Vue 文本插值显示。
- 链接由服务端限制为完整 HTTP(S) URL，拒绝携带用户名密码及反斜杠的地址；前端显示前再次检查协议。服务端不抓取链接目标。嵌入页面采用空 sandbox 权限及 `no-referrer`，只在用户点击后加载。

这些检查不包含通用病毒扫描，也不保证未知文档解析漏洞不会出现；解析库仍需随安全更新维护。

实现参考：[PDF.js 官方示例](https://mozilla.github.io/pdf.js/examples/)、[Apache POI 安全说明](https://poi.apache.org/security.html)、[PDFBox 下载与版本](https://pdfbox.apache.org/download.cgi)、[markdown-it 安全说明](https://github.com/markdown-it/markdown-it/blob/master/docs/safety.md)。

## 成果看板与文件去重（V31）

项目负责人打开工作台的「成果」页时，前端请求 `GET /api/workspace/projects/{id}/outcomes/stats`。看板统计整个项目，列表筛选不改变统计范围。点击状态卡片可筛选列表，再次点击取消。

- 类型、成员贡献和审核状态按当前成果计数。通过率为已通过数除以已通过与已驳回之和，待审核项不进入分母。
- 近 7、14、30 天的趋势按上海时间和版本提交时间统计，重新提交也计一次。文件大小仅合计当前主附件，不含封面和旧版本。
- 服务器在转码前流式计算原文件的 SHA-256。项目与摘要的组合唯一约束防止并发写入重复附件。同一项目的其他成果使用过相同附件时返回 HTTP 409 和 `DUPLICATE_OUTCOME_FILE`，整批提交回滚。同一成果重提可以复用自己的历史附件，不影响其他项目。
- 仅为 V31 生效后新上传的主附件登记摘要。旧图片可能已经转码，无法从存储文件还原原始摘要。封面、文本、链接和相似图片识别不在去重范围内。

## 本机答辩演示

先启动采用 V31 的本地后端及门户。脚本读取 `backend/.env`，只支持本机 MySQL 3307 的 social_practice 开发库。若管理员已改密，运行前用环境变量 `DEMO_ADMIN_PASSWORD` 提供当前密码。在仓库根目录运行以下命令。

```shell
python -m pip install -r scripts/requirements-demo.txt
python -X utf8 scripts/seed_outcome_demo.py
```

脚本创建 4 名虚构学生、项目及成员关系，调用实际接口提交和审核样例，并调整样例时间以展示趋势。媒体文件是演示素材，访谈数据为模拟值。重复运行跳过同名成果，不会重置审核状态。随机密码、账号清单和重复图片位于仓库上一级的 `.local/outcome-demo/`，请勿提交密码文件。

1. 用 accounts.txt 中的负责人账号登录，进入「【答辩演示】一江两岸 · 滨水公共空间调研」的「成果」页。初始共 12 项，8 项通过、2 项驳回、2 项待审，通过率为 80%。
2. 切换至近 30 天，导入当天可看到 13 次提交。点击驳回卡片，打开《访谈结论与改进建议》，对比两个版本和对应审核意见，说明多出的一次提交。
3. 取消筛选，添加图片成果并上传 renamed-demo.png，提交时可看到《沿岸景观 · 日间配色提案》已使用该文件的提示，成果数量不变。
4. 到公开成果库查看该项目，初始仅能看到 8 项已通过成果。若要现场重新提交，建议放在最后，以免改变前面的演示数字。

## 验证

- `mvn -f backend/pom.xml test`
- `npm --prefix frontend run build`
- 启动 portal Vite 服务后：`node frontend/scripts/inspect-outcomes.mjs`

浏览器巡检拦截 API 使用测试数据，不修改实际数据库。截图输出到 `.inspection/outcomes/`。覆盖看板通过率、趋势切换、状态筛选、分类创建、多文件选择、排版/XSS、重新提交、外站 sandbox、PDF Worker 翻页缩放以及手机与深色主题。
