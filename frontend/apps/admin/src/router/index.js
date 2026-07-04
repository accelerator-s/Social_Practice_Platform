import Vue from "vue";
import VueRouter from "vue-router";
import i18n from "@shared/i18n/index.js";
import { preferredLocale } from "@shared/i18n/locale.js";
import { ROUTE } from "@shared/router/route-names.js";
import { registerGuards } from "@shared/router/guards.js";

Vue.use(VueRouter);

const routes = [
  {
    path: "/:locale",
    name: ROUTE.admin.dashboard,
    component: () => import("../pages/dashboard/ReviewDashboard.vue"),
  },
  {
    path: "/:locale/reviews/projects",
    name: ROUTE.admin.projects.list,
    component: () => import("../pages/project-review/ProjectReviewList.vue"),
  },
  {
    path: "/:locale/reviews/projects/:projectId",
    name: ROUTE.admin.projects.detail,
    component: () => import("../pages/project-review/ProjectReviewDetail.vue"),
  },
  {
    path: "/:locale/reviews/outcomes",
    name: ROUTE.admin.outcomes.list,
    component: () => import("../pages/outcome-review/OutcomeReviewList.vue"),
  },
  {
    path: "/:locale/reviews/outcomes/:outcomeId",
    name: ROUTE.admin.outcomes.detail,
    component: () => import("../pages/outcome-review/OutcomeReviewDetail.vue"),
  },
  {
    path: "/:locale/governance",
    name: ROUTE.admin.governance,
    component: () => import("../pages/governance/ReviewGovernance.vue"),
  },
  {
    path: "/:locale/records",
    name: ROUTE.admin.records,
    component: () => import("../pages/records/ReviewRecords.vue"),
  },
  { path: "/", redirect: () => `/${preferredLocale()}` },
  { path: "*", redirect: () => `/${preferredLocale()}` },
];

const router = new VueRouter({
  routes,
  mode: "history",
  base: import.meta.env.BASE_URL,
});

registerGuards(router, { i18n });

export default router;
