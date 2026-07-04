import Vue from "vue";
import VueRouter from "vue-router";
import i18n from "@shared/i18n/index.js";
import { preferredLocale } from "@shared/i18n/locale.js";
import { ROUTE } from "@shared/router/route-names.js";
import { registerGuards } from "@shared/router/guards.js";

Vue.use(VueRouter);

const routes = [
  { path: "/", redirect: () => `/${preferredLocale()}/login` },
  {
    path: "/:locale/login",
    name: ROUTE.auth.login,
    component: () => import("../pages/auth-login/AuthLogin.vue"),
  },
  {
    path: "/:locale/register",
    name: ROUTE.auth.register,
    component: () => import("../pages/auth-register/AuthRegister.vue"),
  },
  {
    path: "/:locale/reset",
    name: ROUTE.auth.reset,
    component: () => import("../pages/auth-reset/AuthReset.vue"),
  },
];

const router = new VueRouter({
  routes,
  mode: "history",
  base: import.meta.env.BASE_URL,
});

registerGuards(router, { i18n });

export default router;
