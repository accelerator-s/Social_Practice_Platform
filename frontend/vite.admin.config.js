import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Admin —— 项目审核 / 成果审核 / 平台治理（专用管理账号，轻量纸面背景）。
export default defineConfig(
  createConfig({
    appName: "admin",
    base: "/admin/",
    port: 5175,
    previewPort: 5175,
    proxy: {
      "/api": { target: "http://localhost:8080", changeOrigin: true },
      "/uploads": { target: "http://localhost:8080", changeOrigin: true },
    },
  })
);
