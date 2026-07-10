// 我的项目工作台数据：USE_API=true 走后端 /api/workspace/projects；false 读 seed。
import myProjectsSeed from "./seed/my-projects.json";
import { USE_API, apiPath, http } from "./http-client.js";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

export async function fetchMyProjects() {
  if (USE_API) return http(apiPath("/workspace/projects"));
  await delay();
  return clone(myProjectsSeed.projects);
}

export async function fetchMyProject(id) {
  if (USE_API) {
    try {
      return await http(apiPath(`/workspace/projects/${encodeURIComponent(id)}`));
    } catch (e) {
      if (e.status === 404) return null;
      throw e;
    }
  }
  await delay();
  const found = myProjectsSeed.projects.find((p) => p.id === id);
  return found ? clone(found) : null;
}

export async function fetchMyProjectStats() {
  if (USE_API) return http(apiPath("/workspace/projects/stats"));
  await delay(200);
  const projects = myProjectsSeed.projects;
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

export async function saveMyProject(payload = {}) {
  if (USE_API) {
    const resp = await http(apiPath(`/workspace/projects/${encodeURIComponent(payload.id)}`), {
      method: "PUT",
      body: JSON.stringify({
        name: payload.name,
        summary: payload.summary,
        province: payload.province,
        centroid: payload.centroid,
      }),
    });
    return { ok: true, id: resp.id, centroid: resp.centroid, province: resp.province };
  }
  await delay(500);
  if (!payload.name || !payload.summary) {
    throw new Error("请填写项目名称与简介");
  }
  return {
    ok: true,
    id: payload.id,
    centroid: payload.centroid || null,
    province: payload.province || "",
  };
}
