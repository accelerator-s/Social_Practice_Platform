import accountSeed from "./seed/account.json";
import notificationsSeed from "./seed/notifications.json";

function delay(ms = 400) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

const USE_API = import.meta.env.VITE_USE_API === "true";
const API_BASE = "/api";
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const SJTU_EMAIL_RE = /^[^\s@]+@sjtu\.edu\.cn$/i;
const AUTH_TOKEN_KEY = "social-practice-auth-token";
const ACCOUNT_EMAIL_KEY = "social-practice-account-email";
// Role cache is only for client-side UX gates; backend authorization uses the server session.
const ROLE_KEY = "social-practice-role";
const COOKIE_MAX_AGE = 60 * 60 * 24 * 30;

function apiPath(path) {
  return `${API_BASE}${path}`;
}

async function http(path, options) {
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
  return USE_API ? !!readStorage(ROLE_KEY) : !!readStorage(AUTH_TOKEN_KEY);
}

export function getRole() {
  return readStorage(ROLE_KEY) || (USE_API ? null : accountSeed.user.role || null);
}

export function setRole(role) {
  if (role) writeStorage(ROLE_KEY, role);
  else removeStorage(ROLE_KEY);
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
  const res = await fetch(apiPath("/account/setup"), {
    method: "POST",
    credentials: "same-origin",
    headers: { "X-Profile-Setup-Code": code },
    body: form,
  });
  if (!res.ok) {
    let body = null;
    try { body = await res.json(); } catch (e) {}
    const error = new Error((body && body.message) || `API ${res.status}`);
    error.status = res.status;
    error.body = body;
    throw error;
  }
  return res.json();
}

export async function uploadAvatar(file) {
  // multipart 上传不能带 JSON Content-Type，浏览器需自行生成 boundary。
  const form = new FormData();
  form.append("file", file);
  const res = await fetch(apiPath("/account/avatar"), {
    method: "POST",
    credentials: "same-origin",
    body: form,
  });
  if (!res.ok) {
    let body = null;
    try {
      body = await res.json();
    } catch (e) {}
    const error = new Error((body && body.message) || `API ${res.status}`);
    error.status = res.status;
    error.body = body;
    throw error;
  }
  return res.json();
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

export async function fetchNotifications() {
  await delay();
  return notificationsSeed
    .map((notification) => ({ ...notification }))
    .sort((a, b) => (a.date < b.date ? 1 : -1));
}

export async function fetchUnreadCount() {
  await delay(200);
  return notificationsSeed.filter((notification) => !notification.read).length;
}

export { USE_API };
