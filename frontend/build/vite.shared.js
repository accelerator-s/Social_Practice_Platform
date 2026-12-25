// 多应用共享 Vite 配置工厂。
// 各应用复用同一套插件、别名与分包策略，只在 root / outDir / base / 端口上各异。
//
// 关键约定：
//  - publicDir 统一指向 frontend/public（字体、geojson、img 等绝对路径 /fonts /geo 对四应用都可用）。
//  - @shared → frontend/shared；@app → 各应用自己的 src（页面引用共享资源用 @shared）。
//  - three → 源码入口、vue → runtime-only，与原单应用构建一致（模板编译在构建期完成）。
//  - 生产关闭 source map。
import { createVuePlugin as vue } from "vite-plugin-vue2";
import glsl from "vite-plugin-glsl";
import path from "node:path";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const frontendRoot = path.resolve(here, "..");
const sharedDir = path.resolve(frontendRoot, "shared");
const publicDir = path.resolve(frontendRoot, "public");

/**
 * @param {Object} opts
 * @param {string} opts.appName    源码应用名（portal/unauth/admin/superadmin）
 * @param {string} [opts.outDirName=opts.appName] 产物目录名
 * @param {string} [opts.base="/"] 部署路径前缀
 * @param {number} opts.port       dev 端口
 * @param {number} opts.previewPort  preview 端口
 * @param {Object} [opts.proxy]    dev 代理：把别的应用前缀转发到其 dev 端口，让本地单源
 *                                 复现生产的同域部署（跨应用跳转、共享登录态才能生效）。
 */
export function createConfig({
  appName,
  outDirName = appName,
  base = "/",
  port,
  previewPort,
  proxy,
}) {
  const appRoot = path.resolve(frontendRoot, "apps", appName);
  const appSrc = path.resolve(appRoot, "src");

  return {
    root: appRoot,
    base,
    publicDir,
    // 四个 dev server 会同时预构建不同的依赖集。隔离缓存避免彼此覆盖
    // browserHash，否则懒加载页面会因 `504 Outdated Optimize Dep` 无法进入。
    cacheDir: path.resolve(frontendRoot, "node_modules", `.vite-${appName}`),
    // .env 位于 frontend/ 根，而各 app root 在 apps/<app>/，需显式指回，否则
    // VITE_AMAP_KEY 读不到。
    envDir: frontendRoot,
    plugins: [vue(), glsl({ compress: false })],
    optimizeDeps: { include: ["portal", "admin"].includes(appName) ? ["pdfjs-dist/build/pdf.mjs"] : [] },
    resolve: {
      alias: [
        { find: "@shared", replacement: sharedDir },
        { find: "@app", replacement: appSrc },
        {
          find: /^three$/,
          replacement: path.resolve(
            frontendRoot,
            "node_modules/three/src/Three.js"
          ),
        },
        { find: /^vue$/, replacement: "vue/dist/vue.runtime.esm.js" },
      ],
    },
    build: {
      outDir: path.resolve(frontendRoot, "dist", outDirName),
      emptyOutDir: true,
      sourcemap: false,
      rollupOptions: {
        output: {
          manualChunks(id) {
            if (!id.includes("node_modules")) return undefined;
            if (id.includes("/pdfjs-dist/")) return "vendor-pdf";
            if (id.includes("/three/examples/")) return "vendor-three-extras";
            if (id.includes("/three/")) return "vendor-three";
            if (id.includes("/gsap/")) return "vendor-animation";
            if (
              id.includes("/vue/") ||
              id.includes("/vue-router/") ||
              id.includes("/vue-i18n/") ||
              id.includes("/vue-meta/")
            ) {
              return "vendor-vue";
            }
            return "vendor";
          },
        },
      },
    },
    // strictPort：端口被占直接报错，避免 portal 被挤到 5174 与 unauth 撞车、代理映射错位。
    server: {
      port, host: true, strictPort: true, proxy,
      // 四个应用构建时会同时复制字体等资源，Windows 监听这些产物会触发 EBUSY。
      watch: { ignored: ["**/dist/**"] },
    },
    preview: { port: previewPort, host: true },
  };
}
