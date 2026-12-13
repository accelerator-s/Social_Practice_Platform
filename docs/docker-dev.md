# 容器化本地开发环境

用 Docker Compose 一次拉起 MySQL 8.4、Mailpit、后端和前端四个应用。宿主机不需要安装 JDK 21、Node.js、MySQL 或 SMTP 服务，依赖与构建产物都落在 Docker 命名卷里，不写进仓库。

适用场景：

- 新协作者第一次跑通项目，不想在本机装一整套运行时。
- 需要一套干净的数据库和邮件收件箱做联调。
- 本机已有其他版本的 JDK / Node / MySQL，不想互相干扰。

## 前置条件

- Docker Desktop（WSL2 后端）或 Linux 上的 Docker Engine + Compose v2。
- 首次启动需要联网拉取镜像和 Maven / npm 依赖。
- 源码通过 bind mount 进入容器，仓库路径不影响使用。

## 服务拓扑

| 服务 | 镜像 | 作用 | 宿主机端口 |
| --- | --- | --- | --- |
| `mysql` | `mysql:8.4` | 数据库，utf8mb4，时区 Asia/Shanghai | 不暴露 |
| `mailpit` | `axllent/mailpit` | 假 SMTP，接收注册 / 找回密码验证码 | `8025`（Web 收件箱） |
| `backend` | 本地构建 `eclipse-temurin:21-jdk` | Spring Boot，Flyway 自动迁移，空库自动建超管 | `8080` |
| `frontend` | `node:22-bookworm` | portal / unauth / admin / superadmin 四个 Vite dev server | `5173` – `5176` |

浏览器统一从 `http://localhost:5173` 进入，跨应用跳转和登录 cookie 与本地直接开发时一致。

## 快速开始

```bash
docker compose up -d --build
```

首次构建会拉取镜像、下载 Maven 3.9.16 和后端依赖、执行 `npm ci`，耗时取决于网络；依赖缓存到命名卷后，后续启动会明显更快。

启动完成后：

| 入口 | 地址 | 账号 |
| --- | --- | --- |
| 平台 | <http://localhost:5173> | `admin` / compose 中的 `APP_BOOTSTRAP_PASSWORD` |
| 邮件收件箱 | <http://localhost:8025> | 无 |
| 后端接口 | <http://localhost:8080/api> | 同上 cookie 会话 |

`admin` 是空库首次启动时自动创建的超级管理员，密码取 compose 里的 `APP_BOOTSTRAP_PASSWORD`。学生注册只允许 `@sjtu.edu.cn` 邮箱，验证码在 Mailpit 的收件箱里查看。

## 配置

### 可覆盖的变量

在仓库根目录新建 `.env`（已被 `.gitignore` 忽略），Compose 会自动读取：

```ini
# 数据库 root 密码，同时作为后端的 DB_PASSWORD
MYSQL_ROOT_PASSWORD=SpDev2026pass

# 超级管理员 admin 的初始密码，至少 8 位且包含字母和数字
APP_BOOTSTRAP_PASSWORD=Admin2026pass

# 高德安全密钥，可留空；只影响地点选择的高德服务请求
APP_AMAP_SECURITY_CODE=

# 高德 Web JSAPI key，可留空；不填时地点选择组件降级为占位提示
VITE_AMAP_KEY=
```

不创建 `.env` 时使用 compose 里的默认值，仅适合本地开发，不要用于任何共享或公网环境。

### 端口

- `5173` portal，`5174` unauth，`5175` admin，`5176` superadmin。
- `8080` 后端，`8025` Mailpit Web。
- MySQL 的 `3306` 和 Mailpit 的 `1025` 只在容器网络内可见，不映射到宿主机，避免与已有服务冲突。

如需用本机客户端连数据库，可以临时执行：

```bash
docker compose exec mysql mysql -uroot -pSpDev2026pass social_practice
```

### 数据卷

| 卷 | 挂载点 | 内容 |
| --- | --- | --- |
| `social-practice_mysql-data` | `/var/lib/mysql` | MySQL 数据 |
| `social-practice_maven-repo` | `/root/.m2` | Maven 发行版与依赖缓存 |
| `social-practice_backend-target` | `/workspace/target` | 后端编译产物 |
| `social-practice_frontend-node-modules` | `/workspace/node_modules` | 前端依赖 |
| `social-practice_uploads-data` | `/data` | 公开图片与私有成果文件 |

`docker compose down` 只停容器，保留卷；`docker compose down -v` 会连卷一起删除，数据库、依赖缓存、上传文件全部清空，下次启动等于全新环境。

## 常用命令

```bash
# 启动 / 停止（保留数据）
docker compose up -d
docker compose stop

# 重新构建后端镜像并启动
docker compose up -d --build backend

# 查看日志
docker compose logs -f backend
docker compose logs -f frontend

# 在容器里跑后端测试（H2 内存库，不依赖 MySQL）
docker compose exec backend mvn test

# 前端依赖变化后重装
docker compose exec frontend npm ci

# 进后端容器排查
docker compose exec backend sh
```

## 实现说明

### 前端代理目标

四个 `vite.*.config.js` 的代理目标改为读取 `VITE_API_TARGET`，默认值仍是 `http://localhost:8080`：

```js
const API_TARGET = process.env.VITE_API_TARGET || "http://localhost:8080";
```

Compose 里给前端设置 `VITE_API_TARGET=http://backend:8080`。不设置时行为与原来完全一致，本机直接 `npm run dev:all` 不受影响。

### 为什么镜像里预装 Maven

Windows 下检出的 `backend/mvnw` 可能是 CRLF 换行，在 Linux 容器里执行会报 `/bin/sh^M: bad interpreter`。为了避免修改仓库里的 `mvnw`，后端镜像直接预装与 `maven-wrapper.properties` 相同版本的 Maven 3.9.16，容器命令使用 `mvn spring-boot:run`。宿主机继续用 `.\mvnw.cmd` 不受影响。

### JDK 与 Node 版本

后端固定 JDK 21，与 `pom.xml` 的 `java.version` 一致。前端固定 Node 22，满足 `frontend/README.md` 要求的 Node 18+。

### 不污染宿主机

- 源码是 bind mount，但 `target/`、`node_modules/`、`.m2/`、上传目录都用命名卷覆盖。
- 宿主机只会出现两个空的 `backend/target`、`frontend/node_modules` 目录，它们是 Docker 在 bind mount 上创建的子挂载点，里面没有文件。
- `npm ci` 而不是 `npm install`，不会改动 `package-lock.json`。

## 与本地直接开发的关系

容器化只是把运行时搬进 Docker，不改变项目本身的启动方式：

- 本机装了 JDK 21 / Node / MySQL 时，仍可按 `README.md` 的流程直接运行。
- 两套方式不要同时占用 `8080`、`5173`–`5176`。
- 容器里的前端只用于开发，正式构建仍走 `npm run build`。

## 故障排查

| 现象 | 处理 |
| --- | --- |
| 镜像拉取超时或中断 | 网络问题，重试 `docker compose pull` 或对应的 `docker pull` |
| 后端启动很慢、日志停在 `Downloading from central` | 首次下载 Maven 依赖，等待完成；依赖会缓存到 `maven-repo` 卷 |
| 端口被占用，容器起不来 | `5173`–`5176`、`8080`、`8025` 被本机进程占用，先停掉对应进程 |
| `mvnw` 报 `/bin/sh^M` | 容器已用镜像内 Maven 绕过；宿主机请用 `.\mvnw.cmd` 或 Git Bash |
| 注册后收不到验证码 | 打开 <http://localhost:8025> 查看；确认没有把 `MAIL_SMTP_STARTTLS_*` 改回 `true` |
| 注册时提示密码太弱 | 密码至少 8 位，且同时包含字母和数字 |
| 页面跳转后登录态丢失 | 只从 `localhost:5173` 访问，不要在 `localhost` 和 `127.0.0.1` 之间混用 |
| `backend/target`、`frontend/node_modules` 出现在宿主机 | 空目录，是挂载点占位，不是构建产物 |

## 安全提醒

- Compose 里的默认密码只用于本地开发，不要提交真实密码，也不要把 `8080`、`8025` 暴露到公网。
- `AUTH_COOKIE_SECURE=false` 是为了本地 HTTP 调试；任何 HTTPS 部署都必须设为 `true`。
- 高德 key 会随前端 bundle 下发到浏览器，防盗用依赖高德控制台的域名白名单；安全密钥只放后端 `APP_AMAP_SECURITY_CODE`。
- 容器数据（数据库、上传文件、依赖缓存）都只存在于命名卷中，`docker compose down -v` 即清除。
