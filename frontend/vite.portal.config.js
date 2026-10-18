import { defineConfig } from "vite";
import { createConfig } from "./build/vite.shared.js";

// Portal —— 公共页面 + 邮箱注册 + 用户中心 + 普通学生功能（含 3D 中国地图）。
// dev 下跨应用跳转由 shared/navigation/app-links.js 按固定端口生成绝对地址；
// 这里的 unauth/admin/superadmin 前缀代理只是兼容在 :5173 上直接输入这些路径，
// 复现生产的同域部署形态。
export default defineConfig({
  ...createConfig({
    appName: "portal",
    port: 5173,
    previewPort: 5173,
    proxy: {
      "/api": { target: "http://localhost:8080", changeOrigin: true },
      "/_AMapService": { target: "http://localhost:8080", changeOrigin: true },
      "/uploads": { target: "http://localhost:8080", changeOrigin: true },
      "/unauth": { target: "http://localhost:5174", changeOrigin: true },
      "/admin": { target: "http://localhost:5175", changeOrigin: true },
      "/superadmin": { target: "http://localhost:5176", changeOrigin: true },
    },
  }),
  // AMap loader 只被申报编辑页的懒加载子树引用，运行中才被依赖扫描发现，
  // 触发重新预构建导致该页首次访问 504；启动时就纳入预构建避免这个竞态。
  optimizeDeps: { include: ["@amap/amap-jsapi-loader", "pdfjs-dist/build/pdf.mjs"] },
});
