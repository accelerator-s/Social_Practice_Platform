import { resolveLocale } from "@shared/router/locale-path.js";

const APP_BASES = {
  portal: "/",
  unauth: "/unauth/",
  admin: "/admin/",
  superadmin: "/superadmin/",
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

export function appUrl(appName, path = "/") {
  return joinUrl(APP_BASES[appName], path);
}

export function goToApp(appName, path = "/") {
  window.location.assign(appUrl(appName, path));
}

// 跨应用跳转表：调用点只传逻辑目标 + 语言，路径在此集中构造，不再散写 "/zh/..."。
const CROSS_APP = {
  portalHome: (locale) => appUrl("portal", `/${locale}`),
  login: (locale) => appUrl("unauth", `/${locale}/login`),
  adminHome: (locale) => appUrl("admin", `/${locale}`),
  superadminHome: (locale) => appUrl("superadmin", `/${locale}`),
  forbidden: (locale) => appUrl("portal", `/${locale}/403`),
};

export function crossAppUrl(key, { locale } = {}) {
  return CROSS_APP[key](resolveLocale(locale));
}

export function goToAppRoute(key, { locale } = {}) {
  window.location.assign(crossAppUrl(key, { locale }));
}
