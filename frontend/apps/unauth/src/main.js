import Vue from "vue";
import VueMeta from "vue-meta";

import App from "./UnauthApp.vue";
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
