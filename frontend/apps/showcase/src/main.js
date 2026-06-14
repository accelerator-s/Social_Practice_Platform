// Showcase 入口 —— 仅本地开发。Vue 2 + vue-router + vue-meta，纸面背景，无 Three.js。
import Vue from "vue";
import VueMeta from "vue-meta";

import App from "./ShowcaseApp.vue";
import router from "./router/index.js";

import "@shared/styles/main.css";
import { initTheme } from "@shared/theme.js";

initTheme();

Vue.use(VueMeta, { keyName: "metaInfo" });
Vue.config.productionTip = false;

new Vue({
  router,
  render: (h) => h(App),
}).$mount("#app");
