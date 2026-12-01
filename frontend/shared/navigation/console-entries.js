import { crossAppUrl } from "./app-links.js";

// 控制台入口只按角色展示：admin 见审核后台，superadmin 两个都见。
// 此处仅控制导航是否显示；路由守卫和后端会话鉴权负责访问权限。
export function consoleEntriesFor(role, locale) {
  const entries = [];
  if (role === "admin" || role === "superadmin") {
    entries.push({ key: "common.console.toAdmin", url: crossAppUrl("adminHome", { locale }) });
  }
  if (role === "superadmin") {
    entries.push({ key: "common.console.toSuperadmin", url: crossAppUrl("superadminHome", { locale }) });
  }
  return entries;
}
