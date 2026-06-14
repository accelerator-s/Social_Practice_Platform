// Workspace 路由 —— 工作台首页 + 项目管理（行程/招募/成员/成果）+ 四步项目编辑。
import Vue from "vue";
import VueRouter from "vue-router";

Vue.use(VueRouter);

const LOCALE = "zh";

const routes = [
  {
    path: `/${LOCALE}`,
    name: "WorkspaceDashboard",
    component: () => import("../pages/dashboard/WorkspaceDashboard.vue"),
  },
  {
    path: `/${LOCALE}/project/:id`,
    name: "ProjectManage",
    component: () => import("../pages/project-manage/ProjectManage.vue"),
  },
  {
    path: `/${LOCALE}/project/:id/edit`,
    name: "ProjectEdit",
    component: () => import("../pages/project-edit/ProjectEdit.vue"),
  },
  { path: "/", redirect: `/${LOCALE}` },
  { path: "*", redirect: `/${LOCALE}` },
];

export default new VueRouter({ routes, mode: "history" });
