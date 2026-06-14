// 工作台的前端模拟数据服务：不连后端、不做鉴权，写操作只改内存，刷新后还原。
// viewerRole（owner/member/viewer）是模拟字段，用来切换三种界面，不是真实权限。

import workspaceSeed from "./seed/workspace.json";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

// 深拷贝一份，避免页面写操作污染 seed 模块单例。
function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

/** 当前用户参与的项目列表（模拟）。 */
export async function fetchMyProjects() {
  await delay();
  return clone(workspaceSeed.projects);
}

/** 单个项目详情（模拟）。 */
export async function fetchWorkspaceProject(id) {
  await delay();
  const found = workspaceSeed.projects.find((p) => p.id === id);
  return found ? clone(found) : null;
}

/** 工作台首页统计（模拟）：项目数 / 待处理申请 / 待审核成果。 */
export async function fetchWorkspaceStats() {
  await delay(200);
  const projects = workspaceSeed.projects;
  return {
    projectCount: projects.length,
    ongoingCount: projects.filter((p) => p.status === "ongoing").length,
    pendingApplications: projects.reduce(
      (n, p) => n + (p.applications || []).filter((a) => a.status === "pending").length,
      0
    ),
    pendingOutcomes: projects.reduce(
      (n, p) => n + (p.outcomes || []).filter((o) => o.status === "pending").length,
      0
    ),
  };
}

/**
 * 模拟保存项目编辑。仅校验必填，不落库。
 * @param {{ id: string, name: string, summary: string }} payload
 */
export async function saveWorkspaceProject(payload = {}) {
  await delay(500);
  if (!payload.name || !payload.summary) {
    throw new Error("请填写项目名称与简介");
  }
  return { ok: true, id: payload.id };
}
