// Superadmin data access. Operational dashboards remain seed-backed; user and
// administrator management use real APIs when VITE_USE_API=true.

import seed from "./seed/superadmin.json";
import { USE_API, apiPath, http } from "./http-client.js";

function delay(ms = 400) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

let mockUsers = clone(seed.users);

export async function fetchOverview() {
  await delay(200);
  return clone(seed.overview);
}

export async function fetchUsers({ query = "", role = "", status = "", page = 0, size = 20 } = {}) {
  if (USE_API) {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (query) params.set("query", query);
    if (role) params.set("role", role);
    if (status) params.set("status", status);
    return http(apiPath(`/superadmin/users?${params.toString()}`));
  }

  await delay();
  const needle = query.trim().toLowerCase();
  const filtered = mockUsers.filter((user) => {
    const matchesQuery = !needle || [user.name, user.email, user.studentId]
      .some((value) => String(value || "").toLowerCase().includes(needle));
    return matchesQuery && (!role || user.role === role) && (!status || user.status === status);
  });
  const start = page * size;
  return {
    items: clone(filtered.slice(start, start + size)),
    totalElements: filtered.length,
    page,
    size,
    totalPages: Math.ceil(filtered.length / size),
  };
}

export async function fetchUser(id) {
  if (USE_API) {
    try {
      return await http(apiPath(`/superadmin/users/${encodeURIComponent(id)}`));
    } catch (error) {
      if (error.status === 404) return null;
      throw error;
    }
  }
  await delay();
  const found = mockUsers.find((user) => String(user.id) === String(id));
  return found ? clone(found) : null;
}

export async function updateUserStatus(id, status, reason = "") {
  if (USE_API) {
    return http(apiPath(`/superadmin/users/${encodeURIComponent(id)}/status`), {
      method: "PUT",
      body: JSON.stringify({ status, reason: reason || null }),
    });
  }
  await delay(200);
  const user = mockUsers.find((item) => String(item.id) === String(id));
  if (!user) throw new Error("User not found");
  user.status = status;
  user.statusReason = status === "disabled" ? reason : null;
  return clone(user);
}

export async function fetchAdmins() {
  if (USE_API) return http(apiPath("/superadmin/admins"));
  await delay();
  return clone(mockUsers.filter((user) => user.role === "admin"));
}

export async function promoteAdmin(userId) {
  if (USE_API) {
    return http(apiPath("/superadmin/admins"), {
      method: "POST",
      body: JSON.stringify({ userId }),
    });
  }
  await delay(200);
  const user = mockUsers.find((item) => String(item.id) === String(userId));
  if (!user) throw new Error("User not found");
  user.role = "admin";
  return clone(user);
}

export async function revokeAdmin(userId) {
  if (USE_API) {
    return http(apiPath(`/superadmin/admins/${encodeURIComponent(userId)}`), { method: "DELETE" });
  }
  await delay(200);
  const user = mockUsers.find((item) => String(item.id) === String(userId));
  if (!user) throw new Error("User not found");
  user.role = "student";
  return clone(user);
}

export async function fetchGovernance() {
  await delay();
  return clone(seed.governance);
}

export async function fetchMonitoring() {
  await delay();
  return clone(seed.monitoring);
}

export async function fetchAlerts() {
  await delay();
  return clone(seed.alerts);
}

export async function fetchAuditLogs() {
  await delay();
  return clone(seed.audit);
}

export async function fetchRunStats() {
  await delay();
  return clone(seed.stats);
}
