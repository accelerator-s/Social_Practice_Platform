// 数据层共享的后端访问工具：数据源开关、路径拼接、带 cookie 的 fetch。
// USE_API=true 时各数据模块走这里访问 /api；false 时读本地 seed（离线 demo）。

export const USE_API = import.meta.env.VITE_USE_API === "true";

const API_BASE = "/api";

export function apiPath(path) {
  return `${API_BASE}${path}`;
}

// 会话认证走 HttpOnly cookie，故带 same-origin 凭证；非 2xx 时把后端 {error,message}
// 包成 Error 抛出，error.message 取后端中文提示，供页面直接展示。
export async function http(path, options) {
  const res = await fetch(path, {
    credentials: "same-origin",
    headers: { "Content-Type": "application/json" },
    ...options,
  });
  if (!res.ok) {
    let body = null;
    try {
      body = await res.json();
    } catch (e) {}
    const error = new Error((body && body.message) || `API ${res.status} ${path}`);
    error.status = res.status;
    error.body = body;
    throw error;
  }
  return res.json();
}
