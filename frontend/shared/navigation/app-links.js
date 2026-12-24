import { safeReturnPath } from "./return-path.js";
import { resolveLocale } from "@shared/router/locale-path.js";

const APP_BASES = {
  portal: "/",
  unauth: "/unauth/",
  admin: "/admin/",
  superadmin: "/superadmin/",
};

// dev 下四个应用各占固定端口（与 vite.*.config.js 保持一致），跨应用跳转必须
// 指向目标应用自己的端口，否则从 :5174/:5175/:5176 直连进入时会落在错误 origin，
// 登录态 cookie 也随之错位。生产是同域路径前缀部署，仍用相对路径。
const DEV_PORTS = {
  portal: "5173",
  unauth: "5174",
  admin: "5175",
  superadmin: "5176",
};

function cleanPath(path = "/") {
  return path.startsWith("/") ? path : `/${path}`;
}

function joinUrl(base, path) {
  const normalizedBase = String(base || "/").replace(/\/+$/, "");
  const normalizedPath = cleanPath(path);
  if (!normalizedBase) return normalizedPath;
  return `${normalizedBase}${normalizedPath}`;
}

// 沿用当前协议与主机名（localhost / 127.0.0.1 / 局域网 IP），只换端口，
// 保证会话 cookie（按 host 存）在跳转前后一致可见。
function devOrigin(appName) {
  const port = DEV_PORTS[appName];
  if (!import.meta.env.DEV || !port || window.location.port === port) return "";
  return `${window.location.protocol}//${window.location.hostname}:${port}`;
}

function appUrl(appName, path = "/") {
  return `${devOrigin(appName)}${joinUrl(APP_BASES[appName], path)}`;
}

// 跨应用跳转表：调用点只传逻辑目标 + 语言，路径在此集中构造，不再散写 "/zh/..."。
const CROSS_APP = {
  portalHome: (locale) => appUrl("portal", `/${locale}`),
  portalProjects: (locale) => appUrl("portal", `/${locale}/projects`),
  portalResults: (locale) => appUrl("portal", `/${locale}/results`),
  workspaceProjects: (locale) => appUrl("portal", `/${locale}/workspace/projects`),
  portalNotifications: (locale) => appUrl("portal", `/${locale}/notifications`),
  portalAccount: (locale) => appUrl("portal", `/${locale}/account`),
  portalPassword: (locale) => appUrl("portal", `/${locale}/account/password`),
  profileSetup: (locale) => appUrl("portal", `/${locale}/account/edit`),
  login: (locale) => appUrl("unauth", `/${locale}/login`),
  adminHome: (locale) => appUrl("admin", `/${locale}`),
  superadminHome: (locale) => appUrl("superadmin", `/${locale}`),
  forbidden: (locale) => appUrl("portal", `/${locale}/403`),
};

export function crossAppUrl(key, { locale, returnTo } = {}) {
  const url = CROSS_APP[key](resolveLocale(locale));
  const path = safeReturnPath(returnTo);
  return path ? `${url}?${new URLSearchParams({ returnTo: path })}` : url;
}

export function goToAppRoute(key, options = {}) {
  window.location.assign(crossAppUrl(key, options));
}

// 管理员在门户通知中心点击待审核通知时，直接跳到审核控制台对应详情。
export function adminProjectReviewUrl(projectId, { locale } = {}) {
  return appUrl(
    "admin",
    `/${resolveLocale(locale)}/reviews/projects/${encodeURIComponent(projectId)}`
  );
}

export function adminOutcomeReviewUrl(outcomeId, { locale } = {}) {
  return appUrl(
    "admin",
    `/${resolveLocale(locale)}/reviews/outcomes/${encodeURIComponent(outcomeId)}`
  );
}

export function resumeAppRoute(returnTo, locale) {
  const path = safeReturnPath(returnTo);
  window.location.assign(path ? new URL(path, new URL(crossAppUrl("portalHome", { locale }), window.location.href)).href : crossAppUrl("portalHome", { locale }));
}
