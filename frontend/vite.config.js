import { defineConfig } from "vite";
import { createVuePlugin as vue } from "vite-plugin-vue2";
import glsl from "vite-plugin-glsl";
import path from "node:path";

// Vue 2.6 SFC + GLSL（着色器字符串/#include）+ JSON seed + import.meta.env 开箱即用。
// dev/preview 默认对未知路由回退到 index.html（SPA history fallback），中文路径刷新不 404。
export default defineConfig({
  plugins: [vue(), glsl({ compress: false })],
  resolve: {
    alias: [
      { find: "@", replacement: path.resolve(__dirname, "src") },
      {
        find: /^three$/,
        replacement: path.resolve(__dirname, "node_modules/three/src/Three.js"),
      },
      // 与 vue-cli 运行时一致：模板编译在构建期完成，运行时用 runtime-only 即可。
      { find: /^vue$/, replacement: "vue/dist/vue.runtime.esm.js" },
    ],
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes("node_modules")) return undefined;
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
  server: { port: 5173, host: true },
  preview: { port: 4173, host: true },
});
