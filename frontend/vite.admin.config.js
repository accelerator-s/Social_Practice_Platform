import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// 后端地址：本机开发默认 localhost:8080；容器编排里由 VITE_API_TARGET 指向 backend 服务。
const API_TARGET = process.env.VITE_API_TARGET || "http://localhost:8080";

// Admin —— 项目审核 / 成果审核 / 平台治理（专用管理账号，轻量纸面背景）。
export default defineConfig(
  createConfig({
    appName: "admin",
    base: "/admin/",
    port: 5175,
    previewPort: 5175,
    proxy: {
      "/api": { target: API_TARGET, changeOrigin: true },
      "/uploads": { target: API_TARGET, changeOrigin: true },
    },
  })
);
