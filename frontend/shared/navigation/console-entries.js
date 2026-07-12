import { crossAppUrl } from "./app-links.js";

// 控制台入口只按角色展示：admin 见审核后台，superadmin 两个都见。
// 这里只是导航层的显隐，真正的访问隔离由目标应用路由守卫与后端会话鉴权兜底。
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
