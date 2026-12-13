import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// 后端地址：本机开发默认 localhost:8080；容器编排里由 VITE_API_TARGET 指向 backend 服务。
const API_TARGET = process.env.VITE_API_TARGET || "http://localhost:8080";

// superadmin —— 运维控制台（超级管理员）：用户管理、行为治理、流量监控、告警、审计、统计。
export default defineConfig(
  createConfig({
    appName: "superadmin",
    base: "/superadmin/",
    port: 5176,
    previewPort: 4176,
    proxy: {
      "/api": { target: API_TARGET, changeOrigin: true },
    },
  })
);
