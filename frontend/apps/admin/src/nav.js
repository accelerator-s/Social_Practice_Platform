// admin 控制台左侧分组导航：概览 / 内容审核 / 平台运营。
import { ROUTE } from "@shared/router/route-names.js";

export const adminNav = [
  {
    caption: "admin.nav.groups.overview",
    items: [
      { name: ROUTE.admin.dashboard, key: "admin.nav.dashboard", icon: "book" },
    ],
  },
  {
    caption: "admin.nav.groups.review",
    items: [
      { name: ROUTE.admin.projects.list, key: "admin.nav.projects", icon: "article" },
      { name: ROUTE.admin.outcomes.list, key: "admin.nav.outcomes", icon: "image" },
      { name: ROUTE.admin.records, key: "admin.nav.records", icon: "clipboard" },
    ],
  },
  {
    caption: "admin.nav.groups.operate",
    items: [
      { name: ROUTE.admin.manage.projects, key: "admin.nav.manageProjects", icon: "flag" },
      { name: ROUTE.admin.mapConfig, key: "admin.nav.mapConfig", icon: "globe" },
    ],
  },
];
