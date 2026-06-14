import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Portal —— 公共页面 + 邮箱注册 + 用户中心 + 普通学生功能（含 3D 中国地图）。
export default defineConfig(
  createConfig({ appName: "portal", port: 5173, previewPort: 4173 })
);
