import Vue from "vue";
import VueRouter from "vue-router";
import i18n from "@shared/i18n/index.js";
import { preferredLocale } from "@shared/i18n/locale.js";
import { ROUTE } from "@shared/router/route-names.js";
import { registerGuards } from "@shared/router/guards.js";
import { fetchCurrentUser, getRole } from "@shared/data/account.js";
import { goToAppRoute } from "@shared/navigation/app-links.js";

Vue.use(VueRouter);

// 运维控制台仅超级管理员可达。
const guard = { requiresAuth: true, roles: ["superadmin"] };

const routes = [
  {
    path: "/:locale",
    name: ROUTE.superadmin.dashboard,
    component: () => import("../pages/dashboard/SuperadminDashboard.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/users",
    name: ROUTE.superadmin.users.list,
    component: () => import("../pages/users/UserList.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/users/:userId",
    name: ROUTE.superadmin.users.detail,
    component: () => import("../pages/users/UserDetail.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/admins",
    name: ROUTE.superadmin.admins,
    component: () => import("../pages/users/AdminManagement.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/governance",
    name: ROUTE.superadmin.governance,
    component: () => import("../pages/governance/SuperadminGovernance.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/monitoring",
    name: ROUTE.superadmin.monitoring,
    component: () => import("../pages/monitoring/TrafficMonitoring.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/alerts",
    name: ROUTE.superadmin.alerts,
    component: () => import("../pages/alerts/AlertCenter.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/audit",
    name: ROUTE.superadmin.audit,
    component: () => import("../pages/audit/AuditLog.vue"),
    meta: { ...guard },
  },
  {
    path: "/:locale/stats",
    name: ROUTE.superadmin.stats,
    component: () => import("../pages/stats/RunStats.vue"),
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
