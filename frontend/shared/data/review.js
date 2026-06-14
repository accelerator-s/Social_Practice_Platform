// 审核控制台的前端模拟数据服务：不连后端、不做鉴权、不持久化。
// 审核动作（通过 / 驳回 / 治理处置）只改内存，刷新后还原，仅用于打通审核交互。

import reviewSeed from "./seed/review.json";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

// 深拷贝，避免页面写操作污染 seed 模块单例。
function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

/** 待审 + 已审项目列表（模拟）。 */
export async function fetchProjectReviews() {
  await delay();
  return clone(reviewSeed.projectReviews);
}

/** 单个待审项目详情（模拟）。 */
export async function fetchProjectReview(id) {
  await delay();
  const found = reviewSeed.projectReviews.find((p) => p.id === id);
  return found ? clone(found) : null;
}

/** 成果审核列表（模拟）。 */
export async function fetchOutcomeReviews() {
  await delay();
  return clone(reviewSeed.outcomeReviews);
}

/** 单个待审成果详情（模拟）。 */
export async function fetchOutcomeReview(id) {
  await delay();
  const found = reviewSeed.outcomeReviews.find((o) => o.id === id);
  return found ? clone(found) : null;
}

/** 审核记录（模拟）。 */
export async function fetchReviewRecords() {
  await delay();
  return clone(reviewSeed.records);
}

/** 平台治理数据（模拟）：被标记的用户 / 内容。 */
export async function fetchGovernance() {
  await delay();
  return clone(reviewSeed.governance);
}

/** 审核首页统计（模拟）。 */
export async function fetchReviewStats() {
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
 * 模拟提交一次审核裁决（项目或成果）。仅校验，不落库。
 * @param {{ id: string, decision: 'approved'|'rejected', note?: string }} payload
 */
export async function submitReviewDecision(payload = {}) {
  await delay(500);
  if (!payload.id || !["approved", "rejected"].includes(payload.decision)) {
    throw new Error("无效的审核裁决");
  }
  if (payload.decision === "rejected" && !payload.note) {
    throw new Error("驳回时必须填写审核意见");
  }
  return { ok: true, id: payload.id, decision: payload.decision };
}
