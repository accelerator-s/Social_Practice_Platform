import Vue from "vue";
import VueRouter from "vue-router";

Vue.use(VueRouter);

const LOCALE = "zh";
const LOGIN_PREVIEW_MODE = import.meta.env.MODE === "login";

const routes = [
  {
    path: LOGIN_PREVIEW_MODE ? `/${LOCALE}/home` : `/${LOCALE}`,
    name: "Home",
    component: () => import("../pages/home/Home.vue"),
    meta: { gl: true },
  },
  ...(LOGIN_PREVIEW_MODE
    ? [{ path: `/${LOCALE}`, redirect: `/${LOCALE}/login` }]
    : []),
  {
    path: `/${LOCALE}/library`,
    name: "ProjectLibrary",
    component: () => import("../pages/project-library/ProjectLibrary.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/project/:id`,
    name: "ProjectDetail",
    component: () => import("../pages/project-detail/ProjectDetail.vue"),
    meta: { gl: true, fadedScene: true, appear: true, belongTo: "Home" },
  },
  {
    path: `/${LOCALE}/project/:id/results`,
    name: "ResultDetail",
    component: () => import("../pages/result-detail/ResultDetail.vue"),
    meta: { gl: true, fadedScene: true, appear: true, belongTo: "ProjectDetail" },
  },
  {
    path: `/${LOCALE}/project/:id/register`,
    name: "ProjectApplication",
    component: () => import("../pages/project-application/ProjectApplication.vue"),
    meta: { gl: true, fadedScene: true, appear: true, belongTo: "ProjectDetail" },
  },
  {
    path: `/${LOCALE}/login`,
    name: "AuthLogin",
    component: () => import("../pages/auth-login/AuthLogin.vue"),
    meta: {
      gl: true,
      fadedScene: true,
      resetMapView: true,
      appear: true,
      hideMenu: true,
    },
  },
  {
    path: `/${LOCALE}/register`,
    name: "AuthRegister",
    component: () => import("../pages/auth-register/AuthRegister.vue"),
    meta: { gl: false },
  },
  {
    path: `/${LOCALE}/reset`,
    name: "AuthReset",
    component: () => import("../pages/auth-reset/AuthReset.vue"),
    meta: { gl: false },
  },
  {
    path: `/${LOCALE}/account`,
    name: "AccountCenter",
    component: () => import("../pages/account-center/AccountCenter.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/account/password`,
    name: "AccountPassword",
    component: () => import("../pages/account-email/AccountEmail.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  { path: `/${LOCALE}/account/email`, redirect: `/${LOCALE}/account/password` },
  {
    path: `/${LOCALE}/notifications`,
    name: "NotificationCenter",
    component: () => import("../pages/notification-center/NotificationCenter.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/my-projects`,
    name: "MyProjects",
    component: () => import("../pages/my-projects/MyProjects.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/my-projects/project/:id`,
    name: "MyProjectManage",
    component: () => import("../pages/my-projects/MyProjectManage.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/my-projects/project/:id/edit`,
    name: "MyProjectEdit",
    component: () => import("../pages/my-projects/MyProjectEdit.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/results`,
    name: "PublicResults",
    component: () => import("../pages/public-results/PublicResults.vue"),
    meta: { gl: true, fadedScene: true, resetMapView: true, appear: true },
  },
  {
    path: `/${LOCALE}/result/:id`,
    name: "PublicResultDetail",
    component: () => import("../pages/public-result-detail/PublicResultDetail.vue"),
    meta: { gl: false },
  },
  {
    path: `/${LOCALE}/403`,
    name: "PageForbidden",
    component: () => import("../pages/page-forbidden/PageForbidden.vue"),
    meta: { gl: false },
  },
  {
    path: `/${LOCALE}/404`,
    name: "PageNotFound",
    component: () => import("../pages/page-not-found/PageNotFound.vue"),
    meta: { gl: false },
  },
  { path: "/", redirect: LOGIN_PREVIEW_MODE ? `/${LOCALE}/login` : `/${LOCALE}` },
  { path: "*", redirect: `/${LOCALE}/404` },
];

export default new VueRouter({ routes, mode: "history" });
