// 审核控制台数据：走后端 /api/admin/**。

import { apiPath, http } from "./http-client.js";

/** 待审 + 已审项目列表。 */
export async function fetchProjectReviews() {
  return http(apiPath("/admin/projects/reviews"));
}

/** 单个项目审核详情。 */
export async function fetchProjectReview(id) {
  try {
    return await http(apiPath(`/admin/projects/reviews/${encodeURIComponent(id)}`));
  } catch (e) {
    if (e.status === 404) return null;
    throw e;
  }
}

/** 待审 + 已审成果列表。 */
export async function fetchOutcomeReviews() {
  return http(apiPath("/admin/outcomes/reviews"));
}

/** 单个成果审核详情。 */
export async function fetchOutcomeReview(id) {
  try {
    return await http(apiPath(`/admin/outcomes/reviews/${encodeURIComponent(id)}`));
  } catch (e) {
    if (e.status === 404) return null;
    throw e;
  }
}

/** 已审记录（项目 + 成果合并，按审核时间倒序）。 */
export async function fetchReviewRecords() {
  return http(apiPath("/admin/reviews/records"));
}

/** 审核首页统计。 */
export async function fetchReviewStats() {
  return http(apiPath("/admin/projects/review-stats"));
}

/**
 * 提交一次项目审核裁决。
 * @param {{ id: string, decision: 'approved'|'rejected', note?: string }} payload
 */
export async function submitReviewDecision(payload = {}) {
  const resp = await http(apiPath(`/admin/projects/reviews/${encodeURIComponent(payload.id)}/decision`), {
    method: "POST",
    body: JSON.stringify({ decision: payload.decision, note: payload.note }),
  });
  return { ok: true, id: resp.id, decision: resp.status };
}

/**
 * 提交一次成果审核裁决。
 * @param {{ id: string, decision: 'approved'|'rejected', note?: string }} payload
 */
export async function submitOutcomeDecision(payload = {}) {
  const resp = await http(apiPath(`/admin/outcomes/reviews/${encodeURIComponent(payload.id)}/decision`), {
    method: "POST",
    body: JSON.stringify({ decision: payload.decision, note: payload.note }),
  });
  return { ok: true, id: resp.id, decision: resp.status };
}
