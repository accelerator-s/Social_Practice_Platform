import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Workspace —— 项目成员 / 负责人工作台（轻量纸面背景，不加载 Three.js）。
export default defineConfig(
  createConfig({ appName: "workspace", port: 5174, previewPort: 4174 })
);
