# 交我实践，知行山海 · 社会实践平台（前端）

社会实践平台的前端用 Vue 2 + Vite 构建，按使用场景拆成四个**独立构建**的应用：

- **portal** — 面向公众与普通学生：3D 中国地图首页、项目库、项目详情、成果库、活动报名、邮箱注册/登录/找回密码、用户中心、通知中心、学生面板。只有 portal 加载 Three.js 3D 地图。
- **workspace** — 面向项目成员与负责人：工作台首页、四步项目编辑、招募、成员、成果管理。
- **review-console** — 面向审核与治理账号：审核首页、项目审核、成果审核、平台治理、审核记录。
- **showcase** — 仅本地开发使用：组件画廊与各角色/状态的总览，不参与正式构建。

四个应用共用 `shared/` 下的视觉、UI 组件、主题、数据层与图标。除 portal 外的应用不加载 Three.js，但用相同的纸面/墨绿/手绘风格（纯 CSS 纹理与渐变）保持一致。

## 环境要求

- Node.js 18+（已在 Node 22 / npm 10 验证）
- 现代浏览器（portal 的 3D 地图需要 WebGL）

## 安装依赖

```bash
cd frontend
npm install
```

## 两种启动方式

### 方式一：单独启动某个应用（按端口）

每个应用各占一个端口，互不干扰，适合专注开发某一端：

```bash
npm run dev:portal      # http://localhost:5173/zh
npm run dev:workspace   # http://localhost:5174/zh
npm run dev:review      # http://localhost:5175/zh
npm run dev:showcase    # http://localhost:5176/
```

`npm run dev` 等同于 `npm run dev:portal`。根路径 `/` 会自动重定向到 `/zh`。

应用之间的跳转用普通 URL 跳转（整页加载，而非单页路由）：开发时指向对应端口，生产时指向路径前缀。

### 方式二：用 showcase 综合调试所有组件与角色

`showcase` 把调试用的两类视图集中在一处，顶部可在两页之间切换，也能随时切换亮/暗主题：

- **组件画廊**（`/`）：一张长页，把全部共享 UI 组件和它们的各种状态集中罗列出来，方便一次性检阅外观。
- **场景预演**（`/scenarios`）：复用工作台真实面板，可在负责人 / 队员 / 访客三种身份之间切换，观察同一套界面的差异，并可把预览约束到 360 / 390 / 768 / 1024 / 1440px 等视口宽度检查窄屏到宽屏的布局。

```bash
npm run dev:showcase    # http://localhost:5176/
```

showcase 只在本地开发使用，不进入正式构建。其中的身份与数据都是写死的演示内容，并非真实权限。

## 构建与预览

每个正式应用单独构建到 `dist/<应用名>`：

```bash
npm run build:portal     # 输出到 dist/portal
npm run build:workspace  # 输出到 dist/workspace
npm run build:review     # 输出到 dist/review-console

npm run build            # 一次构建以上三个正式应用（不含 showcase）
```

预览已构建的产物（Vite 静态预览服务器，无需 Nginx）：

```bash
npm run preview:portal
npm run preview:workspace
npm run preview:review
```

## 部署方式

三个正式应用各自构建为独立目录，在部署层（如 Nginx / 网关）按路径前缀挂载到同一站点：

- `/` → `dist/portal`
- `/workspace/` → `dist/workspace`
- `/review/` → `dist/review-console`

由于审核端是独立产物目录，未来后端只需对 `/review/` 做鉴权，未授权请求直接 404，连页面与脚本都拿不到。

各应用使用 history 模式路由，部署时请把未匹配静态文件的请求回退到对应应用的 `index.html`。

## 边界检查

四个应用必须保持独立，不能跨应用引用彼此的源码（`shared/` 也不能引用任何 `apps/`）：

```bash
npm run verify:boundaries
```

脚本会静态扫描各应用的 import，发现跨界引用即报错。

## 数据层与后端切换

数据访问集中在 `shared/data/`，支持「本地 JSON / 后端 API」双模式，由环境变量切换：

- **当前默认**：`VITE_USE_API=false`，直接读取 `shared/data/seed/*.json` 的演示数据。
- **接入后端**：在 `.env` 设置

  ```
  VITE_USE_API=true
  VITE_API_BASE=https://你的后端域名/api
  ```

  后端按 `shared/data/schema.js` 定义的形状返回 JSON，页面与 3D 引擎无需改动。

## 模拟数据说明

本仓库目前**只有前端**，不含真实登录、权限判断与后端接口。以下部分均为模拟，刷新后还原，交付与上线前需替换为真实后端：

- **账户与通知**（portal）：登录、注册、邮箱验证、找回密码均为前端模拟，不发邮件、不下发真实令牌、不落库。
- **项目身份**（workspace）：项目数据上的 `viewerRole`（owner / member / viewer）是模拟字段，用于切换负责人/队员/访客三种界面，不是真实权限。真实部署时由后端按项目判断身份并拒绝越权写操作。
- **审核动作**（review-console）：通过、驳回、治理处置只改内存，不落库。真实部署时审核端由独立账号与服务端鉴权隔离。
- **各类列表数据**：项目、成果、申请、审核记录等读本地 seed JSON，为演示数据。

## 目录结构

```
frontend/
├─ apps/
│  ├─ portal/           # 公共页面 + 账户 + 学生功能（含 3D 地图）
│  ├─ workspace/        # 项目成员 / 负责人工作台
│  ├─ review-console/   # 审核与治理
│  └─ showcase/         # 组件画廊（仅本地开发）
├─ shared/
│  ├─ components/       # UI 组件、应用壳、导航、内容块、地图浮层等
│  ├─ three/            # 3D 引擎（仅 portal 引用）
│  ├─ data/             # schema + api + 各 seed JSON
│  ├─ styles/           # 全局样式与主题变量
│  ├─ i18n/             # 中文字典
│  ├─ resources/icons/  # SVG 图标
│  └─ theme.js          # 亮/暗主题
├─ build/
│  ├─ vite.shared.js          # 公共 Vite 配置工厂
│  └─ verify-boundaries.mjs   # 跨应用引用检查
├─ public/              # 字体 / GeoJSON 省界 / 图片
└─ vite.{portal,workspace,review,showcase}.config.js
```

## 代码规范

- 单个源文件原则上不超过 750 行，超出按职责拆分为组件、模块或样式文件。
- `pages/` 下只放页面目录，`components/` 下只放分类目录，同一层级不混放文件与目录。
- 入口文件只负责组装与挂载，不承载业务逻辑。

## 技术栈

Vue 2.6 · vue-router 3 · vue-i18n 8 · vue-meta 2 · Three.js 0.128 · GSAP 3，构建用 Vite 4 + `vite-plugin-vue2` + `vite-plugin-glsl`。
