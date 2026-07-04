// Showcase 入口 —— 仅本地开发。Vue 2 + vue-router + vue-meta，纸面背景，无 Three.js。
import Vue from "vue";
import VueMeta from "vue-meta";

import App from "./ShowcaseApp.vue";
import router from "./router/index.js";
import navPlugin from "@shared/router/nav-plugin.js";
import i18n from "@shared/i18n/index.js";

import "@shared/styles/main.css";
import { initTheme } from "@shared/theme.js";

initTheme();

Vue.use(VueMeta, { keyName: "metaInfo" });
Vue.use(navPlugin);
Vue.config.productionTip = false;

// 画廊里会渲染共享组件，其中部分用 $t 取无障碍文案，挂上 i18n 让其正常解析。
new Vue({
  router,
  i18n,
  render: (h) => h(App),
}).$mount("#app");
