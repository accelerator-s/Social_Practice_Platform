// 路由 —— 仅中文(zh)。社会实践平台页面结构：
//   主页(3D 中国地图) → 项目库 → 项目详情 → {成果库, 活动报名}。
// 路径段用 ASCII slug（library/project/results/register/legal）：history 模式下，
// 浏览器存储的 location.pathname 对非 ASCII 字符是 percent-encoded 的，而路由表是
// 解码后的字符串，二者无法匹配会落到 * → 404（直接访问/刷新/收藏中文 URL 时）。
// 用 ASCII slug 从根源避免该问题；界面文案仍为中文（来自 i18n / 组件）。
// 所有导航均使用具名路由（:to="{ name }"），故 slug 变更对页面透明。
// meta.gl: 是否启用常驻 WebGL 场景（主页/404 显示地图；内容页淡化或隐藏，由 App 监听）。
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
    name: "ResultsGallery",
    component: () => import("../pages/results-gallery/ResultsGallery.vue"),
    meta: { gl: true, fadedScene: true, appear: true, belongTo: "ProjectDetail" },
  },
  {
    path: `/${LOCALE}/project/:id/register`,
    name: "ActivityRegistration",
    component: () => import("../pages/activity-registration/ActivityRegistration.vue"),
    meta: { gl: true, fadedScene: true, appear: true, belongTo: "ProjectDetail" },
  },
  {
    path: `/${LOCALE}/404`,
    name: "PageNotFound",
    component: () => import("../pages/page-not-found/PageNotFound.vue"),
    meta: { gl: true },
  },
  { path: "/", redirect: `/${LOCALE}` },
  { path: "*", redirect: `/${LOCALE}/404` },
];

export default new VueRouter({ routes, mode: "history" });
