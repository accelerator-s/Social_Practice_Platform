# 本机浏览器巡检环境

本机已验证可用的环境为 Node.js 22、Java 21、Playwright 1.60.0 和 Chromium 148。Playwright 已加入前端开发依赖，版本已锁定；对应浏览器也已安装，无需重新安装系统组件。

## 启动独立测试后端

在仓库根目录执行：

```bash
cd backend
./mvnw -o spring-boot:run \
  -Dspring-boot.run.useTestClasspath=true \
  '-Dspring-boot.run.arguments=--spring.config.additional-location=file:src/test/resources/application-test.yml --server.address=127.0.0.1 --app.upload.dir=/tmp/social-practice-e2e/uploads --app.upload.private-dir=/tmp/social-practice-e2e/private-uploads'
```

必须显式加载 `application-test.yml`。本次启动时，仅指定 `spring-boot.run.profiles=test` 未能加载测试资源，仍可能使用默认 MySQL 配置。正确启动日志应出现 `Database: jdbc:h2:mem:social_practice`。后端停止后，内存库数据会丢失。测试配置已关闭定时清理与运维扫描。测试超管为 `admin`，密码为测试配置中的 `Bootstrap123`。

## 启动前端

在另一个终端执行：

```bash
cd frontend
npm run dev:all
```

浏览器统一访问 `http://localhost:5173`。认证、审核、运维应用通过该入口的路径代理访问，不需要分别打开其他端口。

## 执行巡检

```bash
cd frontend
INSPECT_EMAIL=admin INSPECT_PASSWORD=Bootstrap123 npm run inspect
```

脚本遍历三个视口和两个主题，检查最终访问地址、脚本错误、失败接口、横向溢出、图片加载失败等，并保存截图和 `report.json`。详情页需要测试库中有相应项目、活动和成果；没有数据时会明确跳过对应路径。无登录凭据时，只检查认证页面。

本次已通过真实接口在内存库中创建 3 个项目、2 项活动、1 条成果。数据初始化脚本暂存于 `/tmp/social-practice-e2e-seed.mjs`，浏览器交互复现脚本位于 `/tmp/social-practice-e2e-flows.mjs`；两者只用于本次本机测试，不能用于已有业务库。

本次完成 276 次路由/设备/主题组合巡检（271 次无脚本、接口或导航错误，5 次超时）及 16 次手机展开状态检查。问题清单、截图和测量记录见 [视觉与交互补充报告](visual-interaction-audit-2026-09-11.md)。重启后原测试项目会丢失，需要重新准备数据。

可选环境变量：

| 变量 | 用途 |
| --- | --- |
| `INSPECT_APPS=portal,admin` | 仅检查指定应用 |
| `INSPECT_DEVICES=mobile` | 仅检查 desktop、tablet、mobile 中指定的视口 |
| `INSPECT_THEMES=light` | 仅检查指定主题 |
| `INSPECT_OUT=/tmp/my-inspection` | 指定输出目录；默认使用带时间戳的新目录 |
| `INSPECT_BROWSER_EXECUTABLE=...` | 指定浏览器可执行文件 |

换机器后先 `npm ci`，再执行 `npm run inspect:browser` 下载相应 Chromium。页面脚本或接口错误、意外跳转会让巡检进程非零退出；布局与对比度的自动检测结果可能误报，需要结合截图核实。

## 首次启动误连 MySQL 的记录

第一次启动时仅指定了 profile，应用短暂连接到本机已有 MySQL，自动维护任务清理了 89 条过期会话和 4 条限流记录。发现后立即停止了该进程，改用上面的命令显式加载测试配置。日志确认连接 H2 内存库后，才开始初始化数据、登录浏览器并执行交互测试。
