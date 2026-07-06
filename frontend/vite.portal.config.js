import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Portal —— 公共页面 + 邮箱注册 + 用户中心 + 普通学生功能（含 3D 中国地图）。
// dev 下把 unauth/admin 前缀代理到各自端口，让 :5173 成为唯一入口，复现生产的同域部署：
// 未登录访问受保护页会跳到真正的 unauth 登录页（而非落回 portal 自身触发 404），
// 且登录写入的 token 与 portal 同源可见，跨应用跳转在本地也能走通。
export default defineConfig(
  createConfig({
    appName: "portal",
    port: 5173,
    previewPort: 5173,
    proxy: {
      "/api": { target: "http://localhost:8080", changeOrigin: true },
      "/unauth": { target: "http://localhost:5174", changeOrigin: true },
      "/admin": { target: "http://localhost:5175", changeOrigin: true },
      "/superadmin": { target: "http://localhost:5176", changeOrigin: true },
    },
  })
);
