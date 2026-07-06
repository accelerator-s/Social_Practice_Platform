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
