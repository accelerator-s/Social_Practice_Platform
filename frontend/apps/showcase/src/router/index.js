// Showcase 路由（仅本地）：组件画廊总览 + 场景预演（身份/视口切换）。
import Vue from "vue";
import VueRouter from "vue-router";
import { ROUTE } from "@shared/router/route-names.js";

Vue.use(VueRouter);

const routes = [
  {
    path: "/",
    name: ROUTE.showcase.home,
    component: () => import("../pages/home/ShowcaseHome.vue"),
  },
  {
    path: "/scenarios",
    name: ROUTE.showcase.scenarios,
    component: () => import("../pages/scenarios/ShowcaseScenarios.vue"),
  },
  { path: "*", redirect: "/" },
];

export default new VueRouter({ routes, mode: "history" });
