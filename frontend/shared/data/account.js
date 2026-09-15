// 账号数据层：认证、资料、通知全部走后端接口。
// 认证凭据是后端 HttpOnly cookie，前端只维护 role-cache 这一层体验缓存。

import { apiPath, http } from "./http-client.js";
import { getCachedRole, setCachedRole } from "./role-cache.js";

export function isAuthenticated() {
  return !!getCachedRole();
}

export function getRole() {
  return getCachedRole() || null;
}

export function setRole(role) {
  setCachedRole(role);
}

export function needsProfileCompletion(user) {
  if (!user || user.role !== "student") return false;
  return [user.name, user.studentId, user.phone, user.college, user.grade]
    .some((value) => value === null || value === undefined || String(value).trim() === "");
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

export async function login({ account, password } = {}) {
  const result = await http(apiPath("/auth/login"), {
    method: "POST",
    body: JSON.stringify({ account, password }),
    redirectOnUnauthorized: false,
  });
  if (result && result.user) setRole(result.user.role);
  return result;
}

export async function logout() {
  try {
    return await http(apiPath("/auth/logout"), { method: "POST" });
  } finally {
    setRole(null);
  }
}

export async function completeProfileSetup(profile, avatar) {
  const form = new FormData();
  form.append("profile", new Blob([JSON.stringify(profile)], { type: "application/json" }));
  if (avatar) form.append("avatar", avatar);
  return http(apiPath("/account/setup"), {
    method: "POST",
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

export async function register({ studentId, email, password, confirm } = {}) {
  const payload = { email, password, confirm };
  if (studentId) payload.studentId = studentId;

  return http(apiPath("/auth/register"), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function verifyEmail({ email, code } = {}) {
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
  const query = new URLSearchParams({ limit: "50" });
  if (cursor) query.set("beforeId", cursor);
  return http(apiPath(`/account/notifications?${query.toString()}`));
}

export async function fetchUnreadCount() {
  const result = await http(apiPath("/account/notifications/unread-count"));
  return result.count;
}

export async function markNotificationRead(notificationId) {
  return http(apiPath(`/account/notifications/${encodeURIComponent(notificationId)}/read`), {
    method: "PUT",
  });
}

export async function markAllNotificationsRead() {
  return http(apiPath("/account/notifications/read-all"), { method: "PUT" });
}
