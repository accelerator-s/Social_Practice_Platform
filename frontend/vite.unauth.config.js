import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Unauth —— 登录 / 注册 / 找回密码（独立账号入口包）。
export default defineConfig(
  createConfig({
    appName: "unauth",
    base: "/unauth/",
    port: 5174,
    previewPort: 5174,
    proxy: {
      "/api": { target: "http://localhost:8080", changeOrigin: true },
    },
  })
);
