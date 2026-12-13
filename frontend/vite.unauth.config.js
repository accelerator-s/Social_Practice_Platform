import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// 后端地址：本机开发默认 localhost:8080；容器编排里由 VITE_API_TARGET 指向 backend 服务。
const API_TARGET = process.env.VITE_API_TARGET || "http://localhost:8080";

// Unauth —— 登录 / 注册 / 找回密码（独立账号入口包）。
export default defineConfig(
  createConfig({
    appName: "unauth",
    base: "/unauth/",
    port: 5174,
    previewPort: 5174,
    proxy: {
      "/api": { target: API_TARGET, changeOrigin: true },
    },
  })
);
