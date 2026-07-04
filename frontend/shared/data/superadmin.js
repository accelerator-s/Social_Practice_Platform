// 运维控制台的前端模拟数据服务：不连后端、不持久化。
// 处置动作（禁用用户、确认/静默告警、治理处置）只改内存，刷新后还原。

import seed from "./seed/superadmin.json";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

/** 运维总览指标（模拟）。 */
export async function fetchOverview() {
  await delay(200);
  return clone(seed.overview);
}

/** 用户列表（模拟）。 */
export async function fetchUsers() {
  await delay();
  return clone(seed.users);
}

/** 单个用户详情（模拟）。 */
export async function fetchUser(id) {
  await delay();
  const found = seed.users.find((u) => u.id === id);
  return found ? clone(found) : null;
}

/** 行为异常检测：被标记的用户与内容（模拟）。 */
export async function fetchGovernance() {
  await delay();
  return clone(seed.governance);
}

/** 流量监控：趋势点与接口指标（模拟）。 */
export async function fetchMonitoring() {
  await delay();
  return clone(seed.monitoring);
}

/** 告警列表（模拟）。 */
export async function fetchAlerts() {
  await delay();
  return clone(seed.alerts);
}

/** 操作日志（模拟）。 */
export async function fetchAuditLogs() {
  await delay();
  return clone(seed.audit);
}

/** 网站运行统计（模拟）。 */
export async function fetchRunStats() {
  await delay();
  return clone(seed.stats);
}
