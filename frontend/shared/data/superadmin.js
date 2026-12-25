// 超级管理员数据层：用户/管理员管理与运维台（概览、治理、监控、告警、审计、统计），
// 全部走后端 /api/superadmin/**。

import { apiPath, http } from "./http-client.js";

export async function fetchOverview() {
  return http(apiPath("/superadmin/overview"));
}

export async function fetchOverviewTrends({ hours = 24, days = 30, months = 6 } = {}) {
  const params = new URLSearchParams({ hours: String(hours), days: String(days), months: String(months) });
  return http(apiPath(`/superadmin/overview/trends?${params.toString()}`));
}

export async function fetchUsers({ query = "", role = "", status = "", page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (query) params.set("query", query);
  if (role) params.set("role", role);
  if (status) params.set("status", status);
  return http(apiPath(`/superadmin/users?${params.toString()}`));
}

export async function fetchUser(id) {
  try {
    return await http(apiPath(`/superadmin/users/${encodeURIComponent(id)}`));
  } catch (error) {
    if (error.status === 404) return null;
    throw error;
  }
}

export async function updateUserStatus(id, status, reason = "") {
  return http(apiPath(`/superadmin/users/${encodeURIComponent(id)}/status`), {
    method: "PUT",
    body: JSON.stringify({ status, reason: reason || null }),
  });
}

export async function fetchAdmins() {
  return http(apiPath("/superadmin/admins"));
}

export async function promoteAdmin(userId) {
  return http(apiPath("/superadmin/admins"), {
    method: "POST",
    body: JSON.stringify({ userId }),
  });
}

export async function revokeAdmin(userId) {
  return http(apiPath(`/superadmin/admins/${encodeURIComponent(userId)}`), { method: "DELETE" });
}

export async function fetchGovernance() {
  return http(apiPath("/superadmin/governance"));
}

export async function disposeGovernanceFlag(flagId) {
  return http(apiPath(`/superadmin/governance/flags/${encodeURIComponent(flagId)}/dispose`), {
    method: "PUT",
  });
}

export async function unlockLoginFromGovernance(flagId) {
  return http(apiPath(`/superadmin/governance/flags/${encodeURIComponent(flagId)}/unlock-login`), {
    method: "PUT",
  });
}

export async function allowlistGovernanceUser(flagId) {
  return http(apiPath(`/superadmin/governance/flags/${encodeURIComponent(flagId)}/allowlist`), {
    method: "PUT",
  });
}

export async function removeGovernanceUserAllowlist(flagId) {
  return http(apiPath(`/superadmin/governance/flags/${encodeURIComponent(flagId)}/remove-allowlist`), {
    method: "PUT",
  });
}

export async function disableGovernanceUser(flagId) {
  return http(apiPath(`/superadmin/governance/flags/${encodeURIComponent(flagId)}/disable-user`), {
    method: "PUT",
  });
}

export async function fetchMonitoring() {
  return http(apiPath("/superadmin/monitoring"));
}

export async function fetchAlerts({ status, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (status && status !== "all") params.set("status", status);
  let totalElements;
  const items = await http(apiPath(`/superadmin/alerts?${params}`), {
    onHeaders(headers) { totalElements = Number(headers.get("X-Total-Count")); },
  });
  return { items, totalElements };
}

export async function updateAlertStatus(alertId, status) {
  return http(apiPath(`/superadmin/alerts/${encodeURIComponent(alertId)}/status`), {
    method: "PUT",
    body: JSON.stringify({ status }),
  });
}

export async function unlockLoginFromAlert(alertId) {
  return http(apiPath(`/superadmin/alerts/${encodeURIComponent(alertId)}/unlock-login`), {
    method: "PUT",
  });
}

export async function fetchAuditLogs({ page = 0, size = 50, query, action, targetUserId } = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (query) params.set("query", query);
  if (action) params.set("action", action);
  if (targetUserId) params.set("targetUserId", targetUserId);
  return http(apiPath(`/superadmin/audit-logs?${params.toString()}`));
}

export async function fetchRunStats() {
  return http(apiPath("/superadmin/stats"));
}
