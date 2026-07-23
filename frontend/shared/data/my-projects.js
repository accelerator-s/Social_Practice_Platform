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

export async function createProject(payload = {}) {
  if (USE_API) {
    return http(apiPath("/workspace/projects"), {
      method: "POST",
      body: JSON.stringify({
        name: payload.name,
        summary: payload.summary,
        province: payload.province,
        centroid: payload.centroid,
      }),
    });
  }
  await delay(500);
  if (!payload.name || !payload.summary) {
    throw new Error("请填写项目名称与简介");
  }
  const project = {
    id: "mock-project-" + Date.now(),
    name: payload.name,
    summary: payload.summary,
    province: payload.province || "",
    centroid: payload.centroid || null,
    category: 0,
    status: "ongoing",
    reviewStatus: "draft",
    memberRole: "owner",
    memberRecruitmentEnabled: false,
    schedule: [],
    members: [],
    applications: [],
    outcomes: [],
  };
  myProjectsSeed.projects.unshift(project);
  return clone(project);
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

/**
 * 审批一条报名申请。
 * @param {string} projectId
 * @param {string} applicationId
 * @param {'approved'|'rejected'} status
 */
export async function decideApplication(projectId, applicationId, status) {
  if (USE_API) {
    return http(
      apiPath(
        `/workspace/projects/${encodeURIComponent(projectId)}/applications/${encodeURIComponent(applicationId)}`
      ),
      { method: "PATCH", body: JSON.stringify({ status }) }
    );
  }
  await delay(300);
  return { ok: true };
}

/**
 * 提交一条成果（进入待审）。
 * @param {string} projectId
 * @param {{ title: string, type: string, url: string, cover?: string, description?: string }} payload
 */
export async function submitOutcome(projectId, payload) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/outcomes`), {
      method: "POST",
      body: JSON.stringify(payload),
    });
  }
  await delay(300);
  return {
    id: `mock-outcome-${Date.now()}`,
    ...clone(payload),
    status: "pending",
    reviewNote: null,
    canResubmit: false,
  };
}

/** 被驳回的成果重新送审。 */
export async function resubmitOutcome(projectId, outcomeId, payload) {
  if (USE_API) {
    return http(
      apiPath(
        `/workspace/projects/${encodeURIComponent(projectId)}/outcomes/${encodeURIComponent(outcomeId)}/resubmit`
      ),
      { method: "POST", body: JSON.stringify(payload) }
    );
  }
  await delay(300);
  return {
    id: outcomeId,
    ...clone(payload),
    status: "pending",
    reviewNote: null,
    canResubmit: false,
  };
}

/** 本项目下的活动列表（含名额占用数）。 */
export async function fetchProjectActivities(projectId) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/activities`));
  }
  await delay(300);
  return [];
}

/**
 * 新建活动。
 * @param {string} projectId
 * @param {{ title: string, date: string, endDate?: string, place: string, capacity?: number, description?: string }} payload
 */
export async function createProjectActivity(projectId, payload) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/activities`), {
      method: "POST",
      body: JSON.stringify(payload),
    });
  }
  await delay(300);
  return { ok: true };
}

export async function updateProjectActivity(projectId, activityId, payload) {
  if (USE_API) {
    return http(
      apiPath(
        `/workspace/projects/${encodeURIComponent(projectId)}/activities/${encodeURIComponent(activityId)}`
      ),
      { method: "PUT", body: JSON.stringify(payload) }
    );
  }
  await delay(300);
  return { ok: true };
}

export async function deleteProjectActivity(projectId, activityId) {
  if (USE_API) {
    return http(
      apiPath(
        `/workspace/projects/${encodeURIComponent(projectId)}/activities/${encodeURIComponent(activityId)}`
      ),
      { method: "DELETE" }
    );
  }
  await delay(300);
  return { ok: true };
}
export async function fetchProjectInvitations() {
  if (USE_API) return http(apiPath("/workspace/project-invitations"));
  await delay(200);
  return [];
}

export async function acceptProjectInvitation(membershipId) {
  if (USE_API) {
    return http(apiPath(`/workspace/project-invitations/${encodeURIComponent(membershipId)}/accept`), {
      method: "POST",
    });
  }
  await delay(200);
  return { ok: true };
}

export async function declineProjectInvitation(membershipId) {
  if (USE_API) {
    return http(apiPath(`/workspace/project-invitations/${encodeURIComponent(membershipId)}/decline`), {
      method: "POST",
    });
  }
  await delay(200);
  return { ok: true };
}

export async function applyProjectMembership(projectId, note = "") {
  if (USE_API) {
    return http(apiPath(`/locations/${encodeURIComponent(projectId)}/membership-applications`), {
      method: "POST",
      body: JSON.stringify({ note }),
    });
  }
  await delay(200);
  return { ok: true };
}

export async function setProjectRecruitment(projectId, enabled) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/recruitment`), {
      method: "PUT",
      body: JSON.stringify({ enabled }),
    });
  }
  await delay(200);
  return { ok: true };
}

export async function inviteProjectMember(projectId, email) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/member-invitations`), {
      method: "POST",
      body: JSON.stringify({ email }),
    });
  }
  await delay(200);
  return { ok: true };
}

export async function fetchMembershipApplications(projectId) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/membership-applications`));
  }
  await delay(200);
  return [];
}

export async function decideMembershipApplication(projectId, membershipId, status) {
  if (USE_API) {
    return http(
      apiPath(
        `/workspace/projects/${encodeURIComponent(projectId)}/membership-applications/${encodeURIComponent(membershipId)}/decision`
      ),
      { method: "POST", body: JSON.stringify({ status }) }
    );
  }
  await delay(200);
  return { ok: true };
}

export async function requestProjectLeave(projectId) {
  if (USE_API) {
    return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/leave`), {
      method: "POST",
    });
  }
  await delay(200);
  return { ok: true };
}

export async function decideProjectLeave(projectId, membershipId, status) {
  if (USE_API) {
    return http(
      apiPath(
        `/workspace/projects/${encodeURIComponent(projectId)}/leave-requests/${encodeURIComponent(membershipId)}/decision`
      ),
      { method: "POST", body: JSON.stringify({ status }) }
    );
  }
  await delay(200);
  return { ok: true };
}

export async function removeProjectMember(projectId, userId) {
  if (USE_API) {
    return http(
      apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/members/${encodeURIComponent(userId)}`),
      { method: "DELETE" }
    );
  }
  await delay(200);
  return { ok: true };
}
