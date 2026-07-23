// 数据层共享的后端访问工具：数据源开关、路径拼接、带 cookie 的 fetch。
// USE_API=true 时各数据模块走这里访问 /api；false 时读本地 seed（离线 demo）。

import { setCachedRole } from "./role-cache.js";
import { preferredLocale } from "../i18n/locale.js";
import { crossAppUrl } from "../navigation/app-links.js";

export const USE_API = import.meta.env.VITE_USE_API === "true";

const API_BASE = "/api";

export function apiPath(path) {
  return `${API_BASE}${path}`;
}

// 角色 cookie 只是体验层缓存，可能比后端会话活得久（会话过期/被吊销后仍在），
// 路由守卫会因此放行。后端一旦回 401 就地清掉角色并强制去登录页，
// 避免页面停留在只报错不跳转的僵死状态。只触发一次，防止并发请求重复跳转。
let redirectingToLogin = false;

function onUnauthorized() {
  setCachedRole(null);
  if (redirectingToLogin) return;
  redirectingToLogin = true;
  window.location.assign(crossAppUrl("login", { locale: preferredLocale() }));
}

// 会话认证走 HttpOnly cookie，故带 same-origin 凭证；非 2xx 时把后端 {error,message}
// 包成 Error 抛出，error.message 取后端中文提示，供页面直接展示。
export async function http(path, { redirectOnUnauthorized = true, ...options } = {}) {
  const isMultipart = typeof FormData !== "undefined" && options.body instanceof FormData;
  const headers = isMultipart
    ? { ...(options.headers || {}) }
    : { "Content-Type": "application/json", ...(options.headers || {}) };
  const res = await fetch(path, {
    credentials: "same-origin",
    ...options,
    headers,
  });
  if (!res.ok) {
    let body = null;
    try {
      body = await res.json();
    } catch (e) {}
    if (res.status === 401 && redirectOnUnauthorized) onUnauthorized();
    const error = new Error((body && body.message) || `API ${res.status} ${path}`);
    error.status = res.status;
    error.body = body;
    throw error;
  }
  return res.json();
}
