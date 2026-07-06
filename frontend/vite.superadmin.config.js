import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// superadmin —— 运维控制台（超级管理员）：用户管理、行为治理、流量监控、告警、审计、统计。
export default defineConfig(
  createConfig({
    appName: "superadmin",
    base: "/superadmin/",
    port: 5176,
    previewPort: 4176,
    proxy: {
      "/api": { target: "http://localhost:8080", changeOrigin: true },
    },
  })
);
