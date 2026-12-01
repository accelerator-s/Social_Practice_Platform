// 超级管理员运维控制台入口：Vue 2 + vue-router + vue-meta。纸面背景，无 Three.js。
import Vue from "vue";
import VueMeta from "vue-meta";

import App from "./SuperadminApp.vue";
import router from "./router/index.js";
import i18n from "@shared/i18n/index.js";
import feedbackPlugin from "@shared/feedback/plugin.js";
import navPlugin from "@shared/router/nav-plugin.js";

import "@shared/styles/main.css";
import { initTheme } from "@shared/theme.js";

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
