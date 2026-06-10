# 交我实践，知行山海 社会实践平台

社会实践平台前端使用 Vue 2 + Three.js 构建：
主页是一张可交互的 **3D 中国地图**，基于 GeoJSON 省界生成地图面与边界，
点击高亮省份进入对应实践项目。

页面结构：

```
主页(3D 中国地图)
  └─ 项目库
       └─ 项目详情
            ├─ 成果库
            └─ 活动报名
```

## 环境要求

- Node.js 18+（已在 Node 22 / npm 10 验证）
- 现代浏览器（需支持 WebGL）

## 启动方式

```bash
cd frontend

# 1. 安装依赖
npm install

# 2. 启动开发服务器
npm run dev
```

打开浏览器访问 **http://localhost:5173/zh** （根路径 `/` 会自动重定向到 `/zh`）。

### 构建与预览生产版本

```bash
npm run build      # 产物输出到 dist/
npm run preview    # 本地预览 dist/，默认 http://localhost:4173/zh
```

## 主要路由

| 路径 | 页面 | 说明 |
|---|---|---|
| `/zh` | 主页 | 3D 中国地图，点击高亮省份进入项目 |
| `/zh/library` | 项目库 | 全部实践项目卡片网格 |
| `/zh/project/:id` | 项目详情 | 富文本 block 内容 + 成果/报名入口 |
| `/zh/project/:id/results` | 成果库 | 图片/视频/文章成果 |
| `/zh/project/:id/register` | 活动报名 | 按活动 `registerFields` 动态生成表单 |
| `/zh/legal` | 法律声明 | |
| `/zh/404` | 404 | |

> 路由使用 history 模式，路径段为 ASCII slug（界面文案仍为中文）。开发与 `vite preview`
> 已内置 SPA history fallback，直接访问 / 刷新 / 收藏这些路径都会正确渲染对应页面。
> 部署到生产服务器时，请将所有未匹配静态文件的请求回退到 `index.html`。

## 数据层与后端切换（预留接口）

数据访问集中在 `src/data/api.js`，支持「本地 JSON / 后端 API」双模式：

- **当前默认**：`VITE_USE_API=false`，直接读取 `src/data/seed/*.json` 的 demo 数据。
- **接入后端**：编辑 `.env`，设置

  ```
  VITE_USE_API=true
  VITE_API_BASE=https://你的后端域名/api
  ```

  后端按 `src/data/schema.js` 定义的形状返回 JSON 即可，**页面与 3D 引擎无需任何改动**。

后端预期接口：

| 方法 | 路径 | 对应函数 |
|---|---|---|
| GET | `/locations` | `fetchLocations()` |
| GET | `/locations/:id` | `fetchLocation(id)` |
| GET | `/locations/:id/activities` | `fetchActivities(id)` |
| GET | `/locations/:id/results` | `fetchResults(id)` |
| POST | `/activities/:id/register` | `submitRegistration(id, payload)` |

## 快速添加一个新地点

向 `src/data/seed/locations.json` 追加一个对象即可（未来管理面板写入的就是同样的结构）：

```jsonc
{
  "id": "新地点拼音",
  "name": "显示名",
  "province": "省份名",        // 必须与 GeoJSON properties.name 完全一致，地图才能高亮
  "adcode": 000000,
  "centroid": [经度, 纬度],
  "category": 0,               // 0 红色教育 / 1 乡村支教 / 2 生态环保
  "hasResults": true,
  "hasRegistration": true,
  "summary": "一句话简介",
  "content": [ /* block 数组：block-paragraph / block-column / block-image / block-highlight */ ]
}
```

地图会自动把 `province` 与 GeoJSON 省界 feature 关联，新地点立即可点。
对应的活动 / 成果分别放入 `seed/activities.json` 与 `seed/results.json`（用 `locationId` 关联）。

## 目录结构

```
frontend/
├─ index.html              # 入口 HTML
├─ vite.config.js          # Vite + vite-plugin-vue2 + vite-plugin-glsl
├─ .env                    # VITE_USE_API / VITE_API_BASE
├─ public/
│  ├─ geo/china-provinces.geojson   # 省界数据（DataV）
│  ├─ img/                 # perlin / paper / 云层 / UI 贴图
│  └─ fonts/               # ShipleyRegular 等字体
└─ src/
   ├─ main.js              # 应用入口
   ├─ App.vue              # 应用壳：常驻 <canvas> + 菜单 + router-view
   ├─ router/              # zh-only 路由（history 模式）
   ├─ i18n/                # vue-i18n 中文字典
   ├─ data/                # schema + api + seed JSON（数据层）
   ├─ three/               # 3D 引擎（着色器 / 材质 / ChinaMap / Province / Raycaster）
   ├─ pages/               # 7 个页面 SFC
   ├─ resources/           # 打包参与 import 的资源（SVG 图标 path 数据等）
   └─ components/          # 共享组件（BaseIcon 等）+ block 组件
```

## 技术栈

Vue 2.6.11 · vue-router 3 · vue-i18n 8 · vue-meta 2 · Three.js 0.128 · GSAP 3 ·
构建：Vite 4 + `vite-plugin-vue2` + `vite-plugin-glsl`。
