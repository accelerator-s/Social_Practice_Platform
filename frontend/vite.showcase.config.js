import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Showcase —— 仅本地开发，展示全部角色 / 状态 / 组件。不参与正式构建。
export default defineConfig(
  createConfig({ appName: "showcase", port: 5177, previewPort: 4177 })
);
