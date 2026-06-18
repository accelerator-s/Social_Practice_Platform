import Vue from "vue";
import VueRouter from "vue-router";

Vue.use(VueRouter);

const LOCALE = "zh";

const routes = [
  { path: "/", redirect: `/${LOCALE}/login` },
  {
    path: `/${LOCALE}/login`,
    name: "AuthLogin",
    component: () => import("../pages/auth-login/AuthLogin.vue"),
  },
  {
    path: `/${LOCALE}/register`,
    name: "AuthRegister",
    component: () => import("../pages/auth-register/AuthRegister.vue"),
  },
  {
    path: `/${LOCALE}/reset`,
    name: "AuthReset",
    component: () => import("../pages/auth-reset/AuthReset.vue"),
  },
];

export default new VueRouter({
  routes,
  mode: "history",
  base: import.meta.env.BASE_URL,
});
