# 社会实践平台 · 前端

这是社会实践平台的前端部分，只包含浏览器侧代码；后端接口另见 `../backend`。整体用 Vue 2 + Vite 构建，按使用场景拆成多个应用入口：

- **portal** — 面向公众与普通学生：3D 中国地图首页、项目库、项目详情、成果库、活动报名、用户中心、通知中心、我的项目、项目管理、四步项目编辑、招募、成员、成果管理。只有 portal 加载 Three.js 3D 地图。
- **unauth** — 独立账号入口包：登录、注册、找回密码，部署在 `/unauth/` 前缀下。
- **admin** — 面向普通管理员：审核首页、项目审核、成果审核、审核记录、项目管理、首页地图配置，部署在 `/admin/` 前缀下。
- **superadmin** — 面向超级管理员的独立运维控制台，包含运维总览、管理员管理、用户列表与详情、行为异常检测、流量监控、告警中心、操作日志和运行统计，部署在 `/superadmin/` 前缀下。

管理端分两层：普通管理员（角色 `admin`）只进 admin；超级管理员（角色 `superadmin`）在 admin 之外还能进 superadmin，并可在两个控制台之间切换。两个控制台改用「顶栏 + 左侧分组选项卡」的壳布局，角色门禁只做前端体验层，真正强制在后端。

应用共用 `shared/` 下的视觉、UI 组件、主题、数据层与图标。除 portal 外的应用不加载 Three.js，但用相同的纸面/墨绿/手绘风格保持一致。

页面文案支持中英双语，字典在 `shared/i18n/{zh,en}/` 下按域拆分。顶部导航有语言切换按钮（随亮暗主题适配），选择的语言存入 `localStorage`，默认中文。路由统一挂在 `/:locale/...` 结构下，语言段用 ASCII（当前为 `zh` / `en`）。

## 环境要求

- Node.js 18+（已在 Node 22 / npm 10 验证）
- 现代浏览器（portal 的 3D 地图需要 WebGL）

## 安装依赖

```bash
cd frontend
npm install
```

## 启动方式

四个正式应用各自一个 dev server，端口固定：portal:5173 / unauth:5174 / admin:5175 / superadmin:5176，`/api` 各自代理到后端 8080。跨应用跳转（登录、退出、403 回落、控制台切换）在 dev 下会自动带上目标应用的端口并沿用当前主机名，从任一端口进入都能走通；登录 cookie 按主机名存储，同一台机器上换端口不丢会话，但不要在 `localhost` 与 `127.0.0.1` 之间混用。涉及登录态的流程需要四个应用一起起：

```bash
npm run dev:all         # 一键起 portal:5173 / unauth:5174 / admin:5175 / superadmin:5176
```

`dev:all` 用 `concurrently` 同时拉起四个应用，Ctrl-C 一并停掉；各应用开了 `strictPort`，端口被占直接报错而非静默改端口。portal 另外把 `/unauth`、`/admin`、`/superadmin` 前缀代理到各自端口，直接在 `:5173` 上输入这些路径也能打开对应应用。

只调试单个应用时用对应命令（此时跨应用跳转和依赖后端的登录态可能走不通）：

```bash
npm run dev:portal      # http://localhost:5173/zh
npm run dev:unauth      # http://localhost:5174/unauth/zh/login
npm run dev:admin       # http://localhost:5175/admin/zh
npm run dev:superadmin  # http://localhost:5176/superadmin/zh
```

`npm run dev` 等同于 `npm run dev:portal`。

页面路由统一挂在 `/:locale/...` 下，语言段用 ASCII（`zh` / `en`，默认 `zh`）。各入口根路径（portal 的 `/`、`/unauth/`、`/admin/`、`/superadmin/`）都会重定向到带语言段的首页，语言取 `localStorage` 中记住的偏好、缺省为 `zh`：例如首次访问 `/` → `/zh`，`/unauth/` → `/unauth/zh/login`；切到英文后再访问则落到 `/en`、`/unauth/en/login`。非法语言段（如 `/fr/...`）由守卫在同名路由内改写为默认语言。

## 构建与预览

每个正式应用单独构建到 `dist/<应用名>`：

```bash
npm run build:portal     # 输出到 dist/portal
npm run build:unauth     # 输出到 dist/unauth
npm run build:admin      # 输出到 dist/admin
npm run build:superadmin        # 输出到 dist/superadmin

npm run build            # 一次构建全部应用：portal + unauth + admin + superadmin
```

预览已构建的产物（Vite 静态预览服务器，无需 Nginx）：

```bash
npm run preview:portal
npm run preview:unauth
npm run preview:admin
npm run preview:superadmin
```

portal、unauth、admin 的预览端口与其开发端口一致：portal 为 5173，unauth 为 5174，admin 为 5175；superadmin 的预览端口为 4176（开发端口 5176 让位给正式连续段）。unauth、admin、superadmin 的预览访问路径仍带 `/unauth/`、`/admin/`、`/superadmin/` 前缀。

## 部署方式

正式应用各自构建为独立目录，在部署层（如 Nginx / 网关）按路径前缀挂载到同一域名：

- `/` → `dist/portal`
- `/unauth/` → `dist/unauth`
- `/admin/` → `dist/admin`
- `/superadmin/` → `dist/superadmin`

四个入口是独立构建产物，不共享入口脚本。部署层按路径前缀把它们挂到同一域名下。

跨包跳转由 `shared/navigation/app-links.js` 统一生成，默认同域路径为：

```
portal: /
unauth: /unauth/
admin: /admin/
superadmin: /superadmin/
```

因此 build 产物默认就是同一个域名下跳转，且 `:locale` 随跳转保留（下面用 `zh` 举例，英文环境同理为 `/en/...`）：portal 的退出登录进入 `/unauth/:locale/login`，unauth 登录成功进入 `/:locale`，控制台的“返回平台首页”进入 `/:locale`，超级管理员在两个控制台之间切换进入 `/admin/:locale`、`/superadmin/:locale`，角色不符被门禁拦截时回落到 portal 的 `/:locale/403`。修改密码是 portal 内部路由 `/:locale/account/password`，不跨应用。跨包跳转只传逻辑目标（`login` / `portalHome` / `adminHome` / `superadminHome` / `forbidden`）+ 当前语言，由 `crossAppUrl` / `goToAppRoute` 生成，不写死 `/zh`。

## 数据层

数据访问集中在 `shared/data/`，全部数据走后端 `/api` 接口，返回 JSON 的形状遵循 `shared/data/schema.js`。dev 下各应用把 `/api` 代理到后端 8080；认证凭据是后端签发的 HttpOnly cookie，前端只维护 `role-cache.js` 这一层角色体验缓存。

## 地图密钥

工作区项目地点选择用高德 Web 端 JSAPI。前端 `frontend/.env` 只配一项：

- `VITE_AMAP_KEY`：Web 端 JSAPI key。会随 bundle 下发到浏览器，属公开项，防盗用靠高德控制台的**域名白名单**，不是靠隐藏；未配置时地点选择组件降级为占位提示，不影响其它页面。

安全密钥（securityJsCode）**不放前端**：存后端配置，由后端代理接口在转发高德服务请求时追加 `jscode`，前端加载 JSAPI 时通过 `serviceHost` 指向该代理走代理方式，密钥不下发到浏览器。代理接口与前端 `serviceHost` 接线随地点选择组件一并实现。

## 目录结构

```
frontend/
├─ apps/
│  ├─ portal/           # 公共页面 + 账户 + 学生功能（含 3D 地图）
│  ├─ unauth/           # 登录 / 注册 / 找回密码
│  ├─ admin/            # 普通管理后台：审核、项目管理、地图配置
│  └─ superadmin/       # 超级管理员运维控制台：用户治理、监控告警、审计统计
├─ shared/
│  ├─ components/       # UI 组件、应用壳、导航、内容块、地图浮层等
│  ├─ three/            # 3D 引擎（仅 portal 引用）
│  ├─ data/             # schema + 各业务域数据访问模块
│  ├─ styles/           # 全局样式与主题变量
│  ├─ i18n/             # 中英双语字典（zh / en，按域拆分）
│  ├─ router/           # 路由名常量、locale 助手、守卫、导航插件
│  ├─ resources/icons/  # SVG 图标
│  └─ theme.js          # 亮/暗主题
├─ build/
│  └─ vite.shared.js          # 公共 Vite 配置工厂
├─ public/              # 字体 / GeoJSON 省界 / 图片
└─ vite.{portal,unauth,admin,superadmin}.config.js
```

## 代码规范

- 单个源文件原则上不超过 750 行，超出按职责拆分为组件、模块或样式文件。
- `pages/` 下只放页面目录，`components/` 下只放分类目录，同一层级不混放文件与目录。
- 入口文件只负责组装与挂载，不承载业务逻辑。
- 路由名唯一来源是 `shared/router/route-names.js` 的 `ROUTE` 常量（`命名空间.资源.动作`），组件里不硬编码路由名字符串；具名跳转用 `$loc` 保留当前语言，跨包跳转走 `crossAppUrl` / `goToAppRoute`。

## 技术栈

Vue 2.6 · vue-router 3 · vue-i18n 8 · vue-meta 2 · Three.js 0.128 · GSAP 3，构建用 Vite 4 + `vite-plugin-vue2` + `vite-plugin-glsl`。
