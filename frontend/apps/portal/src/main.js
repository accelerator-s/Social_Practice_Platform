// 应用入口：Vue 2 + vue-router + vue-i18n + vue-meta。
// 持久全屏 WebGL 画布 + 透明底路由视图。
import Vue from "vue";
import VueMeta from "vue-meta";

import App from "./PortalApp.vue";
import router from "./router/index.js";
import i18n from "@shared/i18n/index.js";
import feedbackPlugin from "@shared/feedback/plugin.js";
import navPlugin from "@shared/router/nav-plugin.js";

import "@shared/styles/main.css";
import { initTheme } from "@shared/theme.js";

// 首屏前应用主题（localStorage → 系统偏好），避免亮暗闪烁。
initTheme();

Vue.use(VueMeta, { keyName: "metaInfo" });
Vue.use(navPlugin);
Vue.use(feedbackPlugin, { i18n });

Vue.config.productionTip = false;

new Vue({
  router,
  i18n,
  render: (h) => h(App),
}).$mount("#app");
