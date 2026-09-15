import Vue from "vue";
import VueRouter from "vue-router";
import i18n from "@shared/i18n/index.js";
import { preferredLocale } from "@shared/i18n/locale.js";
import { ROUTE } from "@shared/router/route-names.js";
import { registerGuards } from "@shared/router/guards.js";
import { fetchCurrentUser } from "@shared/data/account.js";
import MyProjectEdit from "../pages/my-projects/MyProjectEdit.vue";

Vue.use(VueRouter);

const routes = [
  {
    path: "/:locale",
    name: ROUTE.portal.home,
    component: () => import("../pages/home/Home.vue"),
    meta: { gl: true, requiresAuth: true },
  },
  {
    path: "/:locale/projects",
    name: ROUTE.portal.projects.list,
    component: () => import("../pages/project-library/ProjectLibrary.vue"),
    meta: { gl: true, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/projects/:projectId",
    name: ROUTE.portal.projects.detail,
    component: () => import("../pages/project-detail/ProjectDetail.vue"),
    meta: {
      gl: true,
      fadedScene: true,
      appear: true,
      belongTo: ROUTE.portal.home,
      mapFocusParam: "projectId",
      requiresAuth: true,
    },
  },
  {
    path: "/:locale/projects/:projectId/results",
    name: ROUTE.portal.projects.results,
    component: () => import("../pages/result-detail/ResultDetail.vue"),
    meta: {
      gl: true,
      fadedScene: true,
      appear: true,
      belongTo: ROUTE.portal.projects.detail,
      mapFocusParam: "projectId",
      requiresAuth: true,
    },
  },
  {
    path: "/:locale/projects/:projectId/apply",
    name: ROUTE.portal.projects.apply,
    component: () => import("../pages/project-application/ProjectApplication.vue"),
    meta: {
      gl: true,
      fadedScene: true,
      appear: true,
      belongTo: ROUTE.portal.projects.detail,
      mapFocusParam: "projectId",
      requiresAuth: true,
    },
  },
  {
    path: "/:locale/account",
    name: ROUTE.portal.account.profile,
    component: () => import("../pages/account-center/AccountCenter.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/account/password",
    name: ROUTE.portal.account.password,
    component: () => import("../pages/account-password/AccountPassword.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/account/edit",
    name: ROUTE.portal.account.edit,
    component: () => import("../pages/account-profile-edit/AccountProfileEdit.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/account/avatar",
    name: ROUTE.portal.account.avatar,
    component: () => import("../pages/account-avatar/AccountAvatar.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/notifications",
    name: ROUTE.portal.notifications,
    component: () => import("../pages/notification-center/NotificationCenter.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/workspace/projects",
    name: ROUTE.workspace.projects.list,
    component: () => import("../pages/my-projects/MyProjects.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/workspace/projects/new",
    name: ROUTE.workspace.projects.create,
    component: MyProjectEdit,
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/workspace/projects/:projectId",
    name: ROUTE.workspace.projects.detail,
    component: () => import("../pages/my-projects/MyProjectManage.vue"),
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/workspace/projects/:projectId/edit",
    name: ROUTE.workspace.projects.edit,
    component: MyProjectEdit,
    meta: { gl: false, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/results",
    name: ROUTE.portal.results.list,
    component: () => import("../pages/public-results/PublicResults.vue"),
    meta: { gl: true, fadedScene: true, appear: true, requiresAuth: true },
  },
  {
    path: "/:locale/results/:resultId",
    name: ROUTE.portal.results.detail,
    component: () => import("../pages/public-result-detail/PublicResultDetail.vue"),
    meta: { gl: false, requiresAuth: true },
  },
  {
    path: "/:locale/403",
    name: ROUTE.portal.forbidden,
    component: () => import("../pages/page-forbidden/PageForbidden.vue"),
    meta: { gl: false, requiresAuth: true },
  },
  {
    path: "/:locale/404",
    name: ROUTE.portal.notFound,
    component: () => import("../pages/page-not-found/PageNotFound.vue"),
    meta: { gl: false, requiresAuth: true },
  },
  { path: "/", redirect: () => `/${preferredLocale()}` },
  { path: "*", redirect: () => `/${preferredLocale()}/404` },
];

const router = new VueRouter({
  routes,
  mode: "history",
  base: import.meta.env.BASE_URL,
});

registerGuards(router, {
  i18n,
  resolveCurrentUser: fetchCurrentUser,
  profileSetupRouteName: ROUTE.portal.account.edit,
});

export default router;
