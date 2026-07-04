import accountSeed from "./seed/account.json";
import notificationsSeed from "./seed/notifications.json";

function delay(ms = 400) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const AUTH_TOKEN_KEY = "social-practice-auth-token";
const ACCOUNT_EMAIL_KEY = "social-practice-account-email";
// 角色覆盖：默认取种子里的 role，showcase 可写此键在本地切换身份以验证控制台门禁。
const ROLE_KEY = "social-practice-role";
const COOKIE_MAX_AGE = 60 * 60 * 24 * 30;

// 身份态用 cookie 而非 localStorage：cookie 按主机名（忽略端口）共享，
// 各应用独立 dev server（不同端口）与生产同域都能读到同一份登录态与角色。
// path=/ 让 /admin/、/superadmin/ 等前缀都可见。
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
  return !!readStorage(AUTH_TOKEN_KEY);
}

export function getRole() {
  return readStorage(ROLE_KEY) || accountSeed.user.role || null;
}

export function setRole(role) {
  if (role) writeStorage(ROLE_KEY, role);
  else removeStorage(ROLE_KEY);
}

// 供 showcase 直接设置登录态：on=true 写占位 token，on=false 清除。
export function setAuthToken(on) {
  if (on) writeStorage(AUTH_TOKEN_KEY, "mock-token");
  else removeStorage(AUTH_TOKEN_KEY);
}

export async function fetchCurrentUser() {
  await delay();
  return currentUser();
}

export async function fetchAccountStats() {
  await delay();
  return { ...accountSeed.stats };
}

export async function mockLogin({ account, password } = {}) {
  await delay(600);
  if (!account || !password) {
    throw new Error("请输入账号与密码");
  }
  writeStorage(AUTH_TOKEN_KEY, "mock-token");
  return { ok: true, token: "mock-token", user: currentUser() };
}

export async function mockLogout() {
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

export async function mockRegister({ name, email, password, confirm } = {}) {
  await delay(600);
  if (!name || !email || !password) throw new Error("请完整填写注册信息");
  if (!EMAIL_RE.test(email)) throw new Error("邮箱格式不正确");
  if (password !== confirm) throw new Error("两次输入的密码不一致");
  return { ok: true, email, emailVerified: false };
}

export async function mockVerifyEmail(code) {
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
