# 交我实践，知行山海 · 社会实践平台

面向上海交通大学社会实践的交互式平台。

## 项目性质

- 面向公众与学生的社会实践门户：3D 中国地图首页、项目库、项目详情、公开成果库、活动报名。
- 面向项目参与者的工作台：我的项目、项目管理、四步项目编辑、招募与成员、成果管理。
- 面向管理者的两级控制台：普通管理员负责审核与运营，超级管理员额外负责用户治理、监控告警与审计统计。
- 页面文案支持中英双语，默认中文；路由统一挂在 `/:locale/...` 下。

## 组成

仓库分前后端两部分，各自独立构建、独立部署：

- **`frontend/`** — 浏览器侧代码，Vue 2 + Vite，按使用场景拆成 portal / unauth / admin / superadmin 四个正式应用（外加仅本地开发用的 showcase）。只有 portal 加载 Three.js 3D 地图。详见 `frontend/README.md`。
- **`backend/`** — 服务端，Java 21 + Spring Boot 4.0.7 + Maven Wrapper 3.9.16 + MySQL 8.4 LTS，提供接口、鉴权与持久化。详见 `backend/README.md`。
- **`API.md`** — 前端路由与应用入口的接口约定，是前后端对齐路径与前缀的依据。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 前端 | Vue 2.6 · vue-router 3 · vue-i18n 8 · vue-meta 2 · Three.js 0.128 · GSAP 3 · Vite 4 |
| 后端 | Java 21 · Spring Boot 4.0.7 · Maven Wrapper 3.9.16 |
| 数据库 | MySQL 8.4 LTS |

## 目录结构

```
Social_Practice_Platform/
├─ frontend/        # 前端多应用（Vue 2 + Vite）
├─ backend/         # 后端服务（Java 21 + Spring Boot）
├─ API.md           # 前端路由 / 接口约定
└─ README.md        # 本文件
```

## 本地开发

### 前置

- JDK 21（`java -version` 应为 21）
- Node.js 18+ 与 npm
- MySQL 8.4，本地已启动

### 一、准备数据库

后端连接 `jdbc:mysql://localhost:3306/social_practice`，连接串带 `createDatabaseIfNotExist=true`，库不存在会自动建，无需手动建库。数据库账号没有内置默认值，须在下一步 `backend/.env` 里显式填 `DB_USERNAME` / `DB_PASSWORD`，且**密码不能为空**：可以新建一个 `social_practice_app` 账号并授权，或直接用本机现成账号（如 `root`，但要给它设一个非空密码）。

### 二、配置并启动后端

```bash
cd backend
cp .env.example .env         # 必填 DB_USERNAME / DB_PASSWORD，并设 APP_BOOTSTRAP_PASSWORD
./mvnw spring-boot:run       # 默认监听 8080
```

`DB_USERNAME`、`DB_PASSWORD`、`APP_BOOTSTRAP_PASSWORD` 为必填项，任一缺失后端会在连接数据库前直接报错拒绝启动，并列出待补字段；开启邮件功能（`APP_EMAIL_SMTP_ENABLED=true`）时还需填 `MAIL_HOST` / `MAIL_USERNAME` / `MAIL_PASSWORD`。

启动时 Flyway 自动建表与迁移；**数据库为空时会自动创建一个超级管理员**，账号固定为 `admin`，初始密码就是 `.env` 里的 `APP_BOOTSTRAP_PASSWORD`。注册/找回密码依赖邮件验证码，本地默认关闭（`APP_EMAIL_SMTP_ENABLED=false`）；用 `admin` 直接登录即可，无需邮件。

### 三、配置并启动前端

前端是四个独立应用（portal / unauth / admin / superadmin），各自一个 dev server；portal（5173）作为唯一入口，把 `/unauth`、`/admin`、`/superadmin` 前缀代理到各自端口，`/api` 代理到后端 8080。跨应用跳转和登录态都依赖同源，所以本地要把四个一起起，并且**只从 `http://localhost:5173` 访问**。

```bash
cd frontend
# frontend/.env 里确认 VITE_USE_API=true（走后端；false 则读本地演示数据）
npm install
npm run dev:all              # 一键启动 portal:5173 / unauth:5174 / admin:5175 / superadmin:5176
```

`dev:all` 用 `concurrently` 同时拉起四个应用，Ctrl-C 一并停掉。各应用开了 `strictPort`：端口被占会直接报错而非静默改端口，避免 portal 挤到 5174 与 unauth 撞车。只想单独调试某个应用时仍可用 `npm run dev:portal` / `dev:unauth` / `dev:admin` / `dev:superadmin`。

> 不要直接打开 `:5174` / `:5175` / `:5176`：登录 cookie 按来源存，从子应用端口登录会让 portal（5173）看不到会话，页面之间就衔接不上。

### 四、登录

打开 `http://localhost:5173`，跳到登录页后，**账号填 `admin`（无需 `@sjtu.edu.cn` 后缀）**，密码为上面设置的 `APP_BOOTSTRAP_PASSWORD`。学生用交大邮箱注册；登录时同样可只填邮箱前缀，后端会自动补全 `@sjtu.edu.cn`。若要走注册流程，需在 `backend/.env` 打开 `APP_EMAIL_SMTP_ENABLED` 并配置 SMTP 账号。

## 部署方式

前后端分离部署，前端为静态产物，后端为独立服务，二者通过同域接口对接。

**前端**：四个正式应用各自构建到 `frontend/dist/<应用名>`，在部署层（Nginx / 网关）按路径前缀挂到同一域名：

```
/            → dist/portal
/unauth/     → dist/unauth
/admin/      → dist/admin
/superadmin/ → dist/superadmin
```

构建命令：

```bash
cd frontend
npm install
npm run build        # 一次构建 portal + unauth + admin + superadmin（不含 showcase）
```

**后端**：用自带的 Maven Wrapper 打包并运行，连接 MySQL 8.4：

```bash
cd backend
./mvnw clean package
java -jar target/*.jar
```

**前后端连接**：后端在站点根目录提供接口，返回 JSON 的形状遵循 `frontend/shared/data/schema.js`。前端默认读本地演示数据（`VITE_USE_API=false`）；接入后端时在 `frontend/.env` 设 `VITE_USE_API=true` 即可，页面无需改动。管理端角色门禁在前端只做体验层，真正的权限校验在后端强制执行。
