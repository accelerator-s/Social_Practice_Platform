// 数据层共享的后端访问工具：路径拼接、带 cookie 的 fetch。

import { setCachedRole } from "./role-cache.js";
import { preferredLocale } from "../i18n/locale.js";
import { crossAppUrl } from "../navigation/app-links.js";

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
  window.location.assign(crossAppUrl("login", { locale: preferredLocale(), returnTo: window.location.pathname + window.location.search }));
}

// 会话认证走 HttpOnly cookie，故带 same-origin 凭证；非 2xx 时把后端 {error,message}
// 包成 Error 抛出，error.message 取后端中文提示，供页面直接展示。
export async function http(path, { redirectOnUnauthorized = true, onHeaders, ...options } = {}) {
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
  if (onHeaders) onHeaders(res.headers);
  return res.json();
}

// 大文件成果上传使用 XHR 提供进度，其余错误与 fetch 数据层保持同一语义。
export function uploadMultipart(
  path,
  { method = "POST", body, onProgress, redirectOnUnauthorized = true } = {}
) {
  if (typeof XMLHttpRequest === "undefined" || typeof onProgress !== "function") {
    return http(path, { method, body, redirectOnUnauthorized });
  }
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open(method, path);
    xhr.withCredentials = true;
    xhr.responseType = "json";
    xhr.upload.addEventListener("progress", (event) => {
      if (!event.lengthComputable) return;
      onProgress(Math.min(100, Math.round((event.loaded / event.total) * 100)));
    });
    xhr.addEventListener("load", () => {
      const bodyValue = xhr.response || null;
      if (xhr.status >= 200 && xhr.status < 300) {
        onProgress(100);
        resolve(bodyValue);
        return;
      }
      if (xhr.status === 401 && redirectOnUnauthorized) onUnauthorized();
      const error = new Error(
        (bodyValue && bodyValue.message) || `API ${xhr.status} ${path}`
      );
      error.status = xhr.status;
      error.body = bodyValue;
      reject(error);
    });
    xhr.addEventListener("error", () => reject(new Error("网络连接失败，请稍后重试")));
    xhr.addEventListener("abort", () => reject(new Error("上传已取消")));
    xhr.send(body);
  });
}
