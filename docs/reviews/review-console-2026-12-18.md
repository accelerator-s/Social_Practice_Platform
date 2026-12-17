# 审核控制台完善与验证

## 完成内容

- 项目审核、成果审核和审核记录增加关键词搜索、结果数量及刷新入口，保留原有状态/类型筛选。
- 工作台、审核列表、审核详情和地图配置区分加载失败与空数据，失败后可重新加载。
- 项目和成果驳回均要求填写意见；提交前确认，提交中阻止重复点击。遇到已被其他管理员审核的 409 响应时，刷新最新状态。
- 审核成功后使用服务器返回的完整对象更新详情，显示实际保存的审核意见。
- 每次审核在同一事务内写入独立历史记录，保存对象名称、审核人、结论、时间和意见。重新提交、改名不会覆盖此前记录；工作台已审数量按历史次数统计。
- 项目管理增加检索、加载重试和上下架确认；原先跳转只读页的“编辑”入口改为“查看详情”。
- 首页地图配置展示保存失败明细，无改动时禁用保存，未保存时通过站内路由离开会提示。

## 数据库与本机运行

新增 Flyway `V29__review_history.sql`，本机 MySQL 已成功从 V28 升级到 V29，新后端已打包并启动。

迁移只导入项目和成果表中仍然存在的审核结论。升级前已被重新提交覆盖的历史无法凭空恢复。新记录使用独立编号，时间精确到秒；接口字段名称保持不变。

审核入口：<http://localhost:5175/admin/zh>。使用现有管理员账号登录。重启电脑后可使用仓库根目录已有的 `start-website.cmd` 启动网站。

## 验证结果

| 验证 | 结果 |
| --- | --- |
| `ReviewHistoryIntegrationTest` | 1 项通过：权限、空意见、重提、历史快照、重复裁决及统计 |
| `ProjectDeclarationIntegrationTest` | 12 项通过 |
| `ProjectIntegrationTest` | 14 项通过，覆盖项目审核、公开展示及运营配置等既有链路 |
| `OutcomeIntegrationTest` | 14 项通过，增加重提后历史保留断言；拆分测试辅助类后重新运行也通过 |
| 审核前端生产构建 | 通过；PDF 依赖包仍有大于 500 kB 的体积提示 |
| 页面巡检 | 28 组通过：桌面/手机、亮/暗主题，含英文工作台抽检 |
| 模拟审核交互 | 加载失败重试、列表检索、空意见拦截、确认、409 冲突刷新、结论回显和历史检索通过 |
| 源码检查 | `git diff --check` 通过；扫描的 Java、JS、Vue、MJS 源文件均不超过 750 行 |

本机数据库没有项目和成果样例，真实页面巡检覆盖空状态，详情操作使用拦截接口的模拟材料验证，没有写入真实业务数据。后端业务回归使用隔离的 H2 数据库。本轮未运行全部后端测试类。

巡检脚本原先可能将尚未加载内容的控制台空壳当作就绪页面，已改为等待页面标题或错误状态。手机原始页面与修正后的截图均确认正常。

## 复验

后端在 `backend` 目录执行：

```powershell
.\mvnw.cmd -B '-Dtest=ReviewHistoryIntegrationTest,ProjectDeclarationIntegrationTest,ProjectIntegrationTest,OutcomeIntegrationTest' test
```

前端在 `frontend` 目录执行：

```powershell
node node_modules/vite/bin/vite.js build --config vite.admin.config.js
# 按现有巡检说明设置 INSPECT_EMAIL、INSPECT_PASSWORD，勿将凭据提交到仓库。
$env:INSPECT_APPS = 'admin'
$env:INSPECT_DEVICES = 'desktop,mobile'
$env:INSPECT_REVIEW_CHECKS = '1'
node scripts/inspect.mjs
```

未安装 Playwright 浏览器时可设置 `INSPECT_BROWSER_EXECUTABLE` 指向本机 Edge。当前本机结果位于 `.dist/review-inspect/report.json`、`.dist/review-inspect.log`、`.dist/review-tests.log` 和 `.dist/review-outcome-tests.log`，这些是忽略提交的运行产物。
