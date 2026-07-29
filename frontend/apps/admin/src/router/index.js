import Vue from "vue";
import VueRouter from "vue-router";
import i18n from "@shared/i18n/index.js";
import { preferredLocale } from "@shared/i18n/locale.js";
import { ROUTE } from "@shared/router/route-names.js";
import { registerGuards } from "@shared/router/guards.js";
import { fetchCurrentUser, getRole } from "@shared/data/account.js";
import { goToAppRoute } from "@shared/navigation/app-links.js";

Vue.use(VueRouter);

// 管理后台业务路由统一要求登录，且角色须为普通/超级管理员。
const guard = { requiresAuth: true, roles: ["admin", "superadmin"] };

const routes = [
  {
    path: "/:locale",
    name: ROUTE.admin.dashboard,
    component: () => import("../pages/dashboard/ReviewDashboard.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/reviews/projects",
    name: ROUTE.admin.projects.list,
    component: () => import("../pages/project-review/ProjectReviewList.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/reviews/projects/:projectId",
    name: ROUTE.admin.projects.detail,
    component: () => import("../pages/project-review/ProjectReviewDetail.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/reviews/outcomes",
    name: ROUTE.admin.outcomes.list,
    component: () => import("../pages/outcome-review/OutcomeReviewList.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/reviews/outcomes/:outcomeId",
    name: ROUTE.admin.outcomes.detail,
    component: () => import("../pages/outcome-review/OutcomeReviewDetail.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/records",
    name: ROUTE.admin.records,
    component: () => import("../pages/records/ReviewRecords.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/manage/projects",
    name: ROUTE.admin.manage.projects,
    component: () => import("../pages/project-manage/ProjectManageList.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/map-config",
    name: ROUTE.admin.mapConfig,
    component: () => import("../pages/map-config/MapConfig.vue"),
    meta: { ...guard },
  },
  { path: "/", redirect: () => `/${preferredLocale()}` },
  { path: "*", redirect: () => `/${preferredLocale()}` },
];

const router = new VueRouter({
  routes,
  mode: "history",
  base: import.meta.env.BASE_URL,
});

registerGuards(router, {
  i18n,
  getRole,
  resolveCurrentUser: fetchCurrentUser,
  onForbidden: ({ locale }) => goToAppRoute("forbidden", { locale }),
});

export default router;
