// 审核控制台数据：USE_API=true 走后端 /api/admin/**；false 读 seed。

import reviewSeed from "./seed/review.json";
import { USE_API, apiPath, http } from "./http-client.js";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

// 深拷贝，避免页面写操作污染 seed 模块单例。
function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

/** 待审 + 已审项目列表。 */
export async function fetchProjectReviews() {
  if (USE_API) return http(apiPath("/admin/projects/reviews"));
  await delay();
  return clone(reviewSeed.projectReviews);
}

/** 单个项目审核详情。 */
export async function fetchProjectReview(id) {
  if (USE_API) {
    try {
      return await http(apiPath(`/admin/projects/reviews/${encodeURIComponent(id)}`));
    } catch (e) {
      if (e.status === 404) return null;
      throw e;
    }
  }
  await delay();
  const found = reviewSeed.projectReviews.find((p) => p.id === id);
  return found ? clone(found) : null;
}

/** 待审 + 已审成果列表。 */
export async function fetchOutcomeReviews() {
  if (USE_API) return http(apiPath("/admin/outcomes/reviews"));
  await delay();
  return clone(reviewSeed.outcomeReviews);
}

/** 单个成果审核详情。 */
export async function fetchOutcomeReview(id) {
  if (USE_API) {
    try {
      return await http(apiPath(`/admin/outcomes/reviews/${encodeURIComponent(id)}`));
    } catch (e) {
      if (e.status === 404) return null;
      throw e;
    }
  }
  await delay();
  const found = reviewSeed.outcomeReviews.find((o) => o.id === id);
  return found ? clone(found) : null;
}

/** 已审记录（项目 + 成果合并，按审核时间倒序）。 */
export async function fetchReviewRecords() {
  if (USE_API) return http(apiPath("/admin/reviews/records"));
  await delay();
  return clone(reviewSeed.records);
}

/** 审核首页统计。 */
export async function fetchReviewStats() {
  if (USE_API) return http(apiPath("/admin/projects/review-stats"));
  await delay(200);
  const { projectReviews, outcomeReviews, records } = reviewSeed;
  return {
    pendingProjects: projectReviews.filter((p) => p.status === "pending").length,
    pendingOutcomes: outcomeReviews.filter((o) => o.status === "pending").length,
    reviewedTotal: records.length,
    flagged:
      reviewSeed.governance.flaggedUsers.length +
      reviewSeed.governance.flaggedContent.length,
  };
}

/**
 * 提交一次项目审核裁决。
 * @param {{ id: string, decision: 'approved'|'rejected', note?: string }} payload
 */
export async function submitReviewDecision(payload = {}) {
  if (USE_API) {
    const resp = await http(apiPath(`/admin/projects/reviews/${encodeURIComponent(payload.id)}/decision`), {
      method: "POST",
      body: JSON.stringify({ decision: payload.decision, note: payload.note }),
    });
    return { ok: true, id: resp.id, decision: resp.status };
  }
  await delay(500);
  if (!payload.id || !["approved", "rejected"].includes(payload.decision)) {
    throw new Error("无效的审核裁决");
  }
  if (payload.decision === "rejected" && !payload.note) {
    throw new Error("驳回时必须填写审核意见");
  }
  return { ok: true, id: payload.id, decision: payload.decision };
}

/**
 * 提交一次成果审核裁决。
 * @param {{ id: string, decision: 'approved'|'rejected', note?: string }} payload
 */
export async function submitOutcomeDecision(payload = {}) {
  if (USE_API) {
    const resp = await http(apiPath(`/admin/outcomes/reviews/${encodeURIComponent(payload.id)}/decision`), {
      method: "POST",
      body: JSON.stringify({ decision: payload.decision, note: payload.note }),
    });
    return { ok: true, id: resp.id, decision: resp.status };
  }
  await delay(500);
  if (!payload.id || !["approved", "rejected"].includes(payload.decision)) {
    throw new Error("无效的审核裁决");
  }
  if (payload.decision === "rejected" && !payload.note) {
    throw new Error("驳回时必须填写审核意见");
  }
  return { ok: true, id: payload.id, decision: payload.decision };
}
