import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Review Console —— 项目审核 / 成果审核 / 平台治理（专用管理账号，轻量纸面背景）。
export default defineConfig(
  createConfig({ appName: "review-console", port: 5175, previewPort: 4175 })
);
