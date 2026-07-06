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
  if (USE_API) {
    try {
      const user = await http(apiPath("/account/me"));
      setRole(user.role);
      return user;
    } catch (e) {
      if (e.status === 401) setRole(null);
      throw e;
    }
  }
  await delay();
  return currentUser();
}

export async function fetchAccountStats() {
  await delay();
  return { ...accountSeed.stats };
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

export async function mockChangeEmail({ email, code } = {}) {
  await delay(500);
  if (!EMAIL_RE.test(String(email || ""))) {
    throw new Error("邮箱格式不正确");
  }
  if (!/^\d{6}$/.test(String(code || ""))) {
    throw new Error("请输入 6 位数字验证码");
  }
  writeStorage(ACCOUNT_EMAIL_KEY, email);
  return { ok: true, user: currentUser() };
}

export async function mockChangePassword({
  currentPassword,
  newPassword,
  confirmPassword,
} = {}) {
  await delay(500);
  if (!currentPassword || !newPassword || !confirmPassword) {
    throw new Error("请完整填写密码信息");
  }
  if (String(newPassword).length < 6) {
    throw new Error("新密码至少 6 位");
  }
  if (newPassword !== confirmPassword) {
    throw new Error("两次输入的新密码不一致");
  }
  return { ok: true };
}

export async function mockRegister({ name, studentId, email, password, confirm } = {}) {
  const payload = { name, email, password, confirm };
  if (studentId) payload.studentId = studentId;

  if (USE_API) {
    return http(apiPath("/auth/register"), {
      method: "POST",
      body: JSON.stringify(payload),
    });
  }

  await delay(600);
  if (!name || !email || !password) throw new Error("请完整填写注册信息");
  if (!EMAIL_RE.test(email)) throw new Error("邮箱格式不正确");
  if (!SJTU_EMAIL_RE.test(email)) throw new Error("请使用上海交通大学邮箱");
  if (password !== confirm) throw new Error("两次输入的密码不一致");
  return { ok: true, email, emailVerified: false, devVerificationCode: "123456" };
}

export async function mockVerifyEmail(payload) {
  const email = typeof payload === "object" && payload ? payload.email : readStorage(ACCOUNT_EMAIL_KEY);
  const code = typeof payload === "object" && payload ? payload.code : payload;

  if (USE_API) {
    return http(apiPath("/auth/email/verify"), {
      method: "POST",
      body: JSON.stringify({ email, code }),
    });
  }

  await delay(500);
  if (!/^\d{6}$/.test(String(code || ""))) {
    throw new Error("请输入 6 位数字验证码");
  }
  return { ok: true, emailVerified: true };
}

export async function mockRequestReset(email) {
  await delay(500);
  if (!EMAIL_RE.test(String(email || ""))) {
    throw new Error("邮箱格式不正确");
  }
  return { ok: true, sentTo: email };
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
