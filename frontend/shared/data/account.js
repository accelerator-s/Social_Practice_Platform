import accountSeed from "./seed/account.json";
import notificationsSeed from "./seed/notifications.json";
import { USE_API, apiPath, http } from "./http-client.js";
import { getCachedRole, setCachedRole } from "./role-cache.js";

function delay(ms = 400) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const SJTU_EMAIL_RE = /^[^\s@]+@sjtu\.edu\.cn$/i;
const AUTH_TOKEN_KEY = "social-practice-auth-token";
const ACCOUNT_EMAIL_KEY = "social-practice-account-email";
// Role cache is only for client-side UX gates; backend authorization uses the server session.
const COOKIE_MAX_AGE = 60 * 60 * 24 * 30;

function readStorage(key) {
  try {
    const prefix = `${encodeURIComponent(key)}=`;
    const hit = document.cookie.split("; ").find((c) => c.startsWith(prefix));
    return hit ? decodeURIComponent(hit.slice(prefix.length)) : "";
  } catch (e) {
    return "";
  }
}

function writeStorage(key, value) {
  try {
    document.cookie = `${encodeURIComponent(key)}=${encodeURIComponent(
      value
    )}; path=/; max-age=${COOKIE_MAX_AGE}; SameSite=Lax`;
  } catch (e) {}
}

function removeStorage(key) {
  try {
    document.cookie = `${encodeURIComponent(key)}=; path=/; max-age=0; SameSite=Lax`;
  } catch (e) {}
}

function currentUser() {
  const email = readStorage(ACCOUNT_EMAIL_KEY) || accountSeed.user.email;
  return {
    ...accountSeed.user,
    email,
    role: getRole(),
    emailVerified: email === accountSeed.user.email ? accountSeed.user.emailVerified : true,
  };
}

export function isAuthenticated() {
  return USE_API ? !!getCachedRole() : !!readStorage(AUTH_TOKEN_KEY);
}

export function getRole() {
  return getCachedRole() || (USE_API ? null : accountSeed.user.role || null);
}

export function setRole(role) {
  setCachedRole(role);
}

export function setAuthToken(on) {
  if (on) writeStorage(AUTH_TOKEN_KEY, "mock-token");
  else removeStorage(AUTH_TOKEN_KEY);
}

export async function fetchCurrentUser() {
  try {
    const user = await http(apiPath("/account/me"));
    setRole(user.role);
    return user;
  } catch (e) {
    if (e.status === 401) setRole(null);
    throw e;
  }
}

export async function fetchAccountStats() {
  return http(apiPath("/account/stats"));
}

export async function updateProfile({ phone, college, grade, bio } = {}) {
  return http(apiPath("/account/profile"), {
    method: "PUT",
    body: JSON.stringify({ phone, college, grade, bio }),
  });
}

export async function updateProfileField(field, value) {
  return http(apiPath(`/account/profile/${encodeURIComponent(field)}`), {
    method: "PATCH",
    body: JSON.stringify({ value }),
  });
}

export async function mockLogin({ account, password } = {}) {
  if (USE_API) {
    const result = await http(apiPath("/auth/login"), {
      method: "POST",
      body: JSON.stringify({ account, password }),
      redirectOnUnauthorized: false,
    });
    if (result && result.user) setRole(result.user.role);
    return result;
  }

  await delay(600);
  if (!account || !password) {
    throw new Error("请输入邮箱与密码");
  }
  writeStorage(AUTH_TOKEN_KEY, "mock-token");
  return { ok: true, token: "mock-token", user: currentUser() };
}

export async function mockLogout() {
  if (USE_API) {
    try {
      return await http(apiPath("/auth/logout"), { method: "POST" });
    } finally {
      setRole(null);
    }
  }

  await delay(200);
  removeStorage(AUTH_TOKEN_KEY);
  return { ok: true };
}

export async function fetchProfileSetup(code) {
  return http(apiPath("/account/setup"), {
    headers: { "X-Profile-Setup-Code": code },
  });
}

export async function completeProfileSetup(code, profile, avatar) {
  const form = new FormData();
  form.append("profile", new Blob([JSON.stringify(profile)], { type: "application/json" }));
  if (avatar) form.append("avatar", avatar);
  return http(apiPath("/account/setup"), {
    method: "POST",
    headers: { "X-Profile-Setup-Code": code },
    body: form,
  });
}

export async function uploadAvatar(file) {
  // multipart 上传不能带 JSON Content-Type，浏览器需自行生成 boundary。
  const form = new FormData();
  form.append("file", file);
  return http(apiPath("/account/avatar"), {
    method: "POST",
    body: form,
  });
}

export async function removeAvatar() {
  return http(apiPath("/account/avatar"), { method: "DELETE" });
}

export async function changePassword({
  currentPassword,
  newPassword,
  confirmPassword,
} = {}) {
  return http(apiPath("/account/password"), {
    method: "PUT",
    body: JSON.stringify({
      currentPassword,
      password: newPassword,
      confirm: confirmPassword,
    }),
  });
}

export async function register({ name, studentId, email, password, confirm } = {}) {
  const payload = { name, email, password, confirm };
  if (studentId) payload.studentId = studentId;

  return http(apiPath("/auth/register"), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function verifyEmail(payload) {
  const email = typeof payload === "object" && payload ? payload.email : readStorage(ACCOUNT_EMAIL_KEY);
  const code = typeof payload === "object" && payload ? payload.code : payload;

  return http(apiPath("/auth/email/verify"), {
    method: "POST",
    body: JSON.stringify({ email, code }),
  });
}

export async function requestPasswordReset(email) {
  return http(apiPath("/auth/password/reset-request"), {
    method: "POST",
    body: JSON.stringify({ email }),
  });
}

export async function resetPassword(payload) {
  return http(apiPath("/auth/password/reset"), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function fetchNotifications(cursor = null) {
  if (USE_API) {
    const query = new URLSearchParams({ limit: "50" });
    if (cursor) query.set("beforeId", cursor);
    return http(apiPath(`/account/notifications?${query.toString()}`));
  }
  await delay();
  const items = notificationsSeed
    .map((notification) => ({ ...notification }))
    .sort((a, b) => (a.date < b.date ? 1 : -1));
  return { items, nextCursor: null, hasMore: false };
}

export async function fetchUnreadCount() {
  if (USE_API) {
    const result = await http(apiPath("/account/notifications/unread-count"));
    return result.count;
  }
  await delay(200);
  return notificationsSeed.filter((notification) => !notification.read).length;
}

export async function markNotificationRead(notificationId) {
  if (USE_API) {
    return http(apiPath(`/account/notifications/${encodeURIComponent(notificationId)}/read`), {
      method: "PUT",
    });
  }
  await delay(100);
  return { ok: true };
}

export async function markAllNotificationsRead() {
  if (USE_API) {
    return http(apiPath("/account/notifications/read-all"), { method: "PUT" });
  }
  await delay(100);
  return { ok: true };
}

export { USE_API };
