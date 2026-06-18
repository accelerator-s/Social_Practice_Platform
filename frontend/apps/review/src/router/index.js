// Review 路由 —— 审核首页 + 项目审核(列表/详情) + 成果审核(列表/详情) + 治理 + 审核记录。
import Vue from "vue";
import VueRouter from "vue-router";

Vue.use(VueRouter);

const LOCALE = "zh";

const routes = [
  {
    path: `/${LOCALE}`,
    name: "ReviewDashboard",
    component: () => import("../pages/dashboard/ReviewDashboard.vue"),
  },
  {
    path: `/${LOCALE}/projects`,
    name: "ProjectReviewList",
    component: () => import("../pages/project-review/ProjectReviewList.vue"),
  },
  {
    path: `/${LOCALE}/projects/:id`,
    name: "ProjectReviewDetail",
    component: () => import("../pages/project-review/ProjectReviewDetail.vue"),
  },
  {
    path: `/${LOCALE}/outcomes`,
    name: "OutcomeReviewList",
    component: () => import("../pages/outcome-review/OutcomeReviewList.vue"),
  },
  {
    path: `/${LOCALE}/outcomes/:id`,
    name: "OutcomeReviewDetail",
    component: () => import("../pages/outcome-review/OutcomeReviewDetail.vue"),
  },
  {
    path: `/${LOCALE}/governance`,
    name: "ReviewGovernance",
    component: () => import("../pages/governance/ReviewGovernance.vue"),
  },
  {
    path: `/${LOCALE}/records`,
    name: "ReviewRecords",
    component: () => import("../pages/records/ReviewRecords.vue"),
  },
  { path: "/", redirect: `/${LOCALE}` },
  { path: "*", redirect: `/${LOCALE}` },
];

export default new VueRouter({
  routes,
  mode: "history",
  base: import.meta.env.BASE_URL,
});
