// 账户与通知的前端模拟数据服务：不连后端、不做鉴权、不持久化。
// 登录/注册/邮箱验证/找回密码都是内存里的假流程，延时后返回成功，仅用于打通前端交互。
// 数据形状沿用 seed JSON；接后端时可替换为 fetch，与 api.js 的 USE_API 模式一致。

import accountSeed from "./seed/account.json";
import notificationsSeed from "./seed/notifications.json";

// 模拟网络延时，让 loading 态可见。
function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** 当前登录用户资料（模拟）。 */
export async function fetchCurrentUser() {
  await delay();
  return { ...accountSeed.user };
}

/** 用户中心统计数字（模拟）。 */
export async function fetchAccountStats() {
  await delay();
  return { ...accountSeed.stats };
}

/**
 * 模拟登录。任何符合格式的账号 + 非空密码都「成功」。
 * @param {{ account: string, password: string }} payload
 */
export async function mockLogin({ account, password } = {}) {
  await delay(600);
  if (!account || !password) {
    throw new Error("请输入账号与密码");
  }
  return { ok: true, token: "mock-token", user: { ...accountSeed.user } };
}

/**
 * 模拟注册。校验邮箱格式与两次密码一致，成功后返回「待验证邮箱」状态。
 * @param {{ name: string, email: string, password: string, confirm: string }} payload
 */
export async function mockRegister({ name, email, password, confirm } = {}) {
  await delay(600);
  if (!name || !email || !password) throw new Error("请完整填写注册信息");
  if (!EMAIL_RE.test(email)) throw new Error("邮箱格式不正确");
  if (password !== confirm) throw new Error("两次输入的密码不一致");
  return { ok: true, email, emailVerified: false };
}

/**
 * 模拟发送邮箱验证码 / 验证邮箱。任意 6 位数字均「通过」。
 * @param {string} code
 */
export async function mockVerifyEmail(code) {
  await delay(500);
  if (!/^\d{6}$/.test(String(code || ""))) {
    throw new Error("请输入 6 位数字验证码");
  }
  return { ok: true, emailVerified: true };
}

/**
 * 模拟找回密码：发送重置链接（不真正发邮件）。
 * @param {string} email
 */
export async function mockRequestReset(email) {
  await delay(500);
  if (!EMAIL_RE.test(String(email || ""))) {
    throw new Error("邮箱格式不正确");
  }
  return { ok: true, sentTo: email };
}

/** 通知列表（模拟）。按日期倒序。 */
export async function fetchNotifications() {
  await delay();
  return notificationsSeed
    .map((n) => ({ ...n }))
    .sort((a, b) => (a.date < b.date ? 1 : -1));
}

/** 未读通知数（模拟）。 */
export async function fetchUnreadCount() {
  await delay(200);
  return notificationsSeed.filter((n) => !n.read).length;
}
