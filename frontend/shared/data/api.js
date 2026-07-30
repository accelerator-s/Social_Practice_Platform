// 数据访问层：全部数据走 /api 接口，返回值形状遵循 schema.js。
// 首页 3D 地图使用 /api/public/map/**，项目库/详情等业务页使用登录后接口。
// 管理面板写入的「地点 / 活动 / 成果」最终就是这里返回的数据。

import { createLocation, createActivity, createResult } from "./schema.js";
import { apiPath, http } from "./http-client.js";

/** @returns {Promise<import('./schema.js').Location[]>} */
export async function fetchLocations() {
  const raw = await http(apiPath("/locations"));
  return raw.map(createLocation);
}

/** @returns {Promise<import('./schema.js').Location[]>} */
export async function fetchPublicMapLocations() {
  const raw = await http(apiPath("/public/map/locations"));
  return raw.map(createLocation);
}

/** @param {string} id @returns {Promise<import('./schema.js').Location|null>} */
export async function fetchLocation(id) {
  const raw = await http(apiPath(`/locations/${encodeURIComponent(id)}`));
  return raw ? createLocation(raw) : null;
}

/** @param {string} locationId @returns {Promise<import('./schema.js').Activity[]>} */
export async function fetchActivities(locationId) {
  const raw = await http(apiPath(`/locations/${encodeURIComponent(locationId)}/activities`));
  return raw.map(createActivity);
}

/**
 * 读取全部活动，用于地图按省份汇总热度。
 * 优先复用已约定的 location 子路由，避免额外要求 /activities。
 * @param {string[]} [locationIds]
 * @returns {Promise<import('./schema.js').Activity[]>}
 */
export async function fetchAllActivities(locationIds = []) {
  const ids = Array.isArray(locationIds) ? locationIds.filter(Boolean) : [];
  if (ids.length) {
    const groups = await Promise.all(ids.map((id) => fetchActivities(id)));
    return groups.flat();
  }
  const raw = await http(apiPath("/activities"));
  return raw.map(createActivity);
}

/**
 * 首页地图的公开活动热度与 hover 预览数据。
 * @returns {Promise<import('./schema.js').Activity[]>}
 */
export async function fetchPublicMapActivities() {
  const raw = await http(apiPath("/public/map/activities"));
  return raw.map(createActivity);
}

/** @param {string} locationId @returns {Promise<import('./schema.js').Result[]>} */
export async function fetchResults(locationId) {
  const raw = await http(apiPath(`/locations/${encodeURIComponent(locationId)}/results`));
  return raw.map(createResult);
}

/**
 * 全部公开成果（成果库列表页用），按日期倒序。
 * @returns {Promise<import('./schema.js').Result[]>}
 */
export async function fetchAllResults() {
  const raw = await http(apiPath("/results"));
  return raw
    .map(createResult)
    .sort((a, b) => (a.date < b.date ? 1 : -1));
}

/** @param {string} id @returns {Promise<import('./schema.js').Result|null>} */
export async function fetchResult(id) {
  try {
    const raw = await http(apiPath(`/results/${encodeURIComponent(id)}`));
    return raw ? createResult(raw) : null;
  } catch (e) {
    if (e.status === 404) return null;
    throw e;
  }
}

/**
 * 提交报名。
 * @param {string} activityId
 * @param {Record<string,string>} payload
 */
export async function submitRegistration(activityId, payload) {
  return http(apiPath(`/activities/${encodeURIComponent(activityId)}/register`), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

/** 取消当前用户在某个活动中的有效报名。 */
export async function cancelRegistration(activityId) {
  return http(apiPath(`/activities/${encodeURIComponent(activityId)}/registration`), {
    method: "DELETE",
  });
}
