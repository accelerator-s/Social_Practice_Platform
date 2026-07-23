// 全站路由名唯一来源，命名规则：命名空间.资源.动作。
// 各 app 的 router 与所有导航引用都从这里取名，避免字符串散落漂移。
export const ROUTE = {
  portal: {
    home: "portal.home",
    projects: {
      list: "portal.projects.list",
      detail: "portal.projects.detail",
      results: "portal.projects.results",
      apply: "portal.projects.apply",
    },
    results: {
      list: "portal.results.list",
      detail: "portal.results.detail",
    },
    account: {
      profile: "portal.account.profile",
      password: "portal.account.password",
      edit: "portal.account.edit",
      avatar: "portal.account.avatar",
    },
    notifications: "portal.notifications",
    forbidden: "portal.forbidden",
    notFound: "portal.notFound",
  },
  workspace: {
    projects: {
      list: "workspace.projects.list",
      create: "workspace.projects.create",
      detail: "workspace.projects.detail",
      edit: "workspace.projects.edit",
    },
  },
  auth: {
    login: "auth.login",
    register: "auth.register",
    reset: "auth.reset",
  },
  admin: {
    dashboard: "admin.dashboard",
    projects: {
      list: "admin.projects.list",
      detail: "admin.projects.detail",
    },
    outcomes: {
      list: "admin.outcomes.list",
      detail: "admin.outcomes.detail",
    },
    records: "admin.records",
    manage: {
      projects: "admin.manage.projects",
    },
    mapConfig: "admin.mapConfig",
  },
  superadmin: {
    dashboard: "superadmin.dashboard",
    users: {
      list: "superadmin.users.list",
      detail: "superadmin.users.detail",
    },
    admins: "superadmin.admins",
    governance: "superadmin.governance",
    monitoring: "superadmin.monitoring",
    alerts: "superadmin.alerts",
    audit: "superadmin.audit",
    stats: "superadmin.stats",
  },
  showcase: {
    home: "showcase.home",
    scenarios: "showcase.scenarios",
  },
};
