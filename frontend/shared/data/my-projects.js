// 我的项目工作台数据：走后端 /api/workspace/projects。
import { apiPath, http, uploadMultipart } from "./http-client.js";

export async function fetchMyProjects() {
  return http(apiPath("/workspace/projects"));
}

export async function fetchMyProject(id) {
  try {
    return await http(apiPath(`/workspace/projects/${encodeURIComponent(id)}`));
  } catch (e) {
    if (e.status === 404) return null;
    throw e;
  }
}

export async function fetchMyProjectStats() {
  return http(apiPath("/workspace/projects/stats"));
}

// 申报快照始终整体发送，避免部分字段被 PUT 覆盖清空。
function declarationBody(payload = {}) {
  return {
    name: payload.name,
    summary: payload.summary,
    locations: (Array.isArray(payload.locations) ? payload.locations : []).map((location) => ({
      province: location.province,
      adcode: location.adcode ?? null,
      city: location.city,
      cityAdcode: location.cityAdcode ?? null,
      address: location.address || "",
      centroid: location.centroid,
    })),
    category: payload.category ?? 0,
    categoryName: payload.categoryName || "",
    school: payload.school,
    content: typeof payload.content === "string" ? payload.content : "",
    outcomesPlan: payload.outcomesPlan || [],
    schedule: payload.schedule || [],
  };
}

function projectWrite(path, method, payload = {}) {
  const project = declarationBody(payload);
  if (!payload.coverFile) {
    return http(path, { method, body: JSON.stringify(project) });
  }

  const form = new FormData();
  form.append("project", new Blob([JSON.stringify(project)], { type: "application/json" }));
  form.append("cover", payload.coverFile);
  return http(path, { method, body: form });
}

export async function createProject(payload = {}) {
  return projectWrite(apiPath("/workspace/projects"), "POST", payload);
}

export async function saveMyProject(payload = {}) {
  return projectWrite(
    apiPath(`/workspace/projects/${encodeURIComponent(payload.id)}`),
    "PUT",
    payload
  );
}

/**
 * 上传正文插图，返回 { url }，由编辑器写入 Markdown 图片语法。
 * @param {string} projectId
 * @param {File} file
 */
export async function uploadContentImage(projectId, file) {
  const form = new FormData();
  form.append("image", file);
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/content-images`), {
    method: "POST",
    body: form,
  });
}

/** 草稿或被驳回的项目送审。 */
export async function submitProject(id) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(id)}/submit`), {
    method: "POST",
  });
}

/**
 * 审批一条报名申请。
 * @param {string} projectId
 * @param {string} applicationId
 * @param {'approved'|'rejected'} status
 */
export async function decideApplication(projectId, applicationId, status) {
  return http(
    apiPath(
      `/workspace/projects/${encodeURIComponent(projectId)}/applications/${encodeURIComponent(applicationId)}`
    ),
    { method: "PATCH", body: JSON.stringify({ status }) }
  );
}

/**
 * 提交一条成果（进入待审）。
 * @param {string} projectId
 * @param {{ title: string, type: string, description?: string, resourceFile: File, coverFile?: File }} payload
 */
export async function submitOutcome(projectId, payload, onProgress) {
  return uploadMultipart(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/outcomes`), {
    method: "POST",
    body: outcomeForm(payload),
    onProgress,
  });
}

/** 被驳回的成果重新送审。 */
export async function resubmitOutcome(projectId, outcomeId, payload, onProgress) {
  return uploadMultipart(
    apiPath(
      `/workspace/projects/${encodeURIComponent(projectId)}/outcomes/${encodeURIComponent(outcomeId)}/resubmit`
    ),
    { method: "POST", body: outcomeForm(payload), onProgress }
  );
}

function outcomeForm(payload = {}) {
  const form = new FormData();
  const metadata = {
    title: payload.title,
    type: payload.type,
    description: payload.description || "",
  };
  form.append("outcome", new Blob([JSON.stringify(metadata)], { type: "application/json" }));
  if (payload.resourceFile) form.append("resource", payload.resourceFile);
  if (payload.coverFile) form.append("cover", payload.coverFile);
  return form;
}

/** 本项目下的活动列表（含名额占用数）。 */
export async function fetchProjectActivities(projectId) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/activities`));
}

/**
 * 新建活动。
 * @param {string} projectId
 * @param {{ title: string, date: string, endDate?: string, place: string, capacity?: number, description?: string, locationSeqs: number[] }} payload
 */
export async function createProjectActivity(projectId, payload) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/activities`), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function updateProjectActivity(projectId, activityId, payload) {
  return http(
    apiPath(
      `/workspace/projects/${encodeURIComponent(projectId)}/activities/${encodeURIComponent(activityId)}`
    ),
    { method: "PUT", body: JSON.stringify(payload) }
  );
}

export async function deleteProjectActivity(projectId, activityId) {
  return http(
    apiPath(
      `/workspace/projects/${encodeURIComponent(projectId)}/activities/${encodeURIComponent(activityId)}`
    ),
    { method: "DELETE" }
  );
}

export async function fetchProjectInvitations() {
  return http(apiPath("/workspace/project-invitations"));
}

export async function acceptProjectInvitation(membershipId) {
  return http(apiPath(`/workspace/project-invitations/${encodeURIComponent(membershipId)}/accept`), {
    method: "POST",
  });
}

export async function declineProjectInvitation(membershipId) {
  return http(apiPath(`/workspace/project-invitations/${encodeURIComponent(membershipId)}/decline`), {
    method: "POST",
  });
}

export async function applyProjectMembership(projectId, note = "") {
  return http(apiPath(`/locations/${encodeURIComponent(projectId)}/membership-applications`), {
    method: "POST",
    body: JSON.stringify({ note }),
  });
}

export async function fetchCurrentProjectMembership(projectId) {
  return http(apiPath(`/locations/${encodeURIComponent(projectId)}/membership`));
}

export async function setProjectRecruitment(projectId, enabled) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/recruitment`), {
    method: "PUT",
    body: JSON.stringify({ enabled }),
  });
}

export async function setProjectMemberLimit(projectId, memberLimit) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/member-limit`), {
    method: "PUT",
    body: JSON.stringify({ memberLimit }),
  });
}

export async function inviteProjectMember(projectId, email) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/member-invitations`), {
    method: "POST",
    body: JSON.stringify({ email }),
  });
}

export async function fetchMembershipApplications(projectId) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/membership-applications`));
}

export async function decideMembershipApplication(projectId, membershipId, status) {
  return http(
    apiPath(
      `/workspace/projects/${encodeURIComponent(projectId)}/membership-applications/${encodeURIComponent(membershipId)}/decision`
    ),
    { method: "POST", body: JSON.stringify({ status }) }
  );
}

export async function requestProjectLeave(projectId) {
  return http(apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/leave`), {
    method: "POST",
  });
}

export async function decideProjectLeave(projectId, membershipId, status) {
  return http(
    apiPath(
      `/workspace/projects/${encodeURIComponent(projectId)}/leave-requests/${encodeURIComponent(membershipId)}/decision`
    ),
    { method: "POST", body: JSON.stringify({ status }) }
  );
}

export async function removeProjectMember(projectId, userId) {
  return http(
    apiPath(`/workspace/projects/${encodeURIComponent(projectId)}/members/${encodeURIComponent(userId)}`),
    { method: "DELETE" }
  );
}
