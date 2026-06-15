// 路由 —— 仅中文(zh)。社会实践平台页面结构：
//   主页(3D 中国地图) → 项目库 → 项目详情 → {成果库, 活动报名}。
// 路径段用 ASCII slug（library/project/results/register/legal）：history 模式下，
// 浏览器存储的 location.pathname 对非 ASCII 字符是 percent-encoded 的，而路由表是
// 解码后的字符串，二者无法匹配会落到 * → 404（直接访问/刷新/收藏中文 URL 时）。
// 用 ASCII slug 从根源避免该问题；界面文案仍为中文（来自 i18n / 组件）。
// 所有导航均使用具名路由（:to="{ name }"），故 slug 变更对页面透明。
// meta.gl: 是否启用常驻 WebGL 场景（主页/项目页显示地图；内容页及 403/404 用纸面背景，由 App 监听）。
import Vue from "vue";
import VueRouter from "vue-router";

Vue.use(VueRouter);

const LOCALE = "zh";

// 页面全部懒加载，缺失页面只在导航到该路由时报错，不阻塞构建/启动。
const routes = [
  {
    path: `/${LOCALE}`,
    name: "Home",
    component: () => import("../pages/home/Home.vue"),
    meta: { gl: true },
  },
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
  // 账户与通知（P3，模拟）。均 meta.gl:false → AppShell 隐藏 3D 地图，纸面背景由页面自带。
  {
    path: `/${LOCALE}/login`,
    name: "AuthLogin",
    component: () => import("../pages/auth-login/AuthLogin.vue"),
    meta: { gl: false },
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
    meta: { gl: false },
  },
  {
    path: `/${LOCALE}/notifications`,
    name: "NotificationCenter",
    component: () => import("../pages/notification-center/NotificationCenter.vue"),
    meta: { gl: false },
  },
  // 学生功能（P4，模拟）。面板 / 公开成果库 / 站内成果详情，均不加载 3D 地图。
  {
    path: `/${LOCALE}/dashboard`,
    name: "StudentDashboard",
    component: () => import("../pages/student-dashboard/StudentDashboard.vue"),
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
  { path: "/", redirect: `/${LOCALE}` },
  { path: "*", redirect: `/${LOCALE}/404` },
];

export default new VueRouter({ routes, mode: "history" });
