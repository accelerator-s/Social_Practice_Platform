// 超级管理员控制台左侧分组导航：概览 / 用户与治理 / 监控与告警 / 审计与统计。
import { ROUTE } from "@shared/router/route-names.js";

export const superadminNav = [
  {
    caption: "superadmin.nav.groups.overview",
    items: [
      { name: ROUTE.superadmin.dashboard, key: "superadmin.nav.dashboard", icon: "book" },
    ],
  },
  {
    caption: "superadmin.nav.groups.userGov",
    items: [
      { name: ROUTE.superadmin.users.list, detailName: ROUTE.superadmin.users.detail, key: "superadmin.nav.users", icon: "users" },
      { name: ROUTE.superadmin.admins, key: "superadmin.nav.admins", icon: "user-circle" },
      { name: ROUTE.superadmin.governance, key: "superadmin.nav.governance", icon: "alert" },
    ],
  },
  {
    caption: "superadmin.nav.groups.monitor",
    items: [
      { name: ROUTE.superadmin.monitoring, key: "superadmin.nav.monitoring", icon: "search" },
      { name: ROUTE.superadmin.alerts, key: "superadmin.nav.alerts", icon: "bell" },
    ],
  },
  {
    caption: "superadmin.nav.groups.audit",
    items: [
      { name: ROUTE.superadmin.audit, key: "superadmin.nav.audit", icon: "clipboard" },
      { name: ROUTE.superadmin.stats, key: "superadmin.nav.stats", icon: "calendar" },
    ],
  },
];
