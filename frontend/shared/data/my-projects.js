import myProjectsSeed from "./seed/my-projects.json";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

export async function fetchMyProjects() {
  await delay();
  return clone(myProjectsSeed.projects);
}

export async function fetchMyProject(id) {
  await delay();
  const found = myProjectsSeed.projects.find((p) => p.id === id);
  return found ? clone(found) : null;
}

export async function fetchMyProjectStats() {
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
