// 数据访问层 —— 静态 JSON / 后端 API 双模式
//
// 现状：USE_API=false，直接读本地 seed JSON（demo 数据）。
// 接后端：把 .env 里 VITE_USE_API 设为 true，后端按 schema.js 的形状
//        在 /api 前缀下提供 JSON 接口即可，页面无需改动。
//        首页 3D 地图使用 /api/public/map/**，项目库/详情等业务页使用登录后接口。
//
// 管理面板写入的「地点 / 活动 / 成果」最终就是这里返回的数据。

import { createLocation, createActivity, createResult } from "./schema.js";

import locationsSeed from "./seed/locations.json";
import activitiesSeed from "./seed/activities.json";
import resultsSeed from "./seed/results.json";

const USE_API = import.meta.env.VITE_USE_API === "true";
const API_BASE = "/api";

function apiPath(path) {
  return `${API_BASE}${path}`;
}

async function http(path, options) {
  const res = await fetch(path, {
    headers: { "Content-Type": "application/json" },
    ...options,
  });
  if (!res.ok) throw new Error(`API ${res.status} ${path}`);
  return res.json();
}

/** @returns {Promise<import('./schema.js').Location[]>} */
export async function fetchLocations() {
  const raw = USE_API ? await http(apiPath("/locations")) : locationsSeed;
  return raw.map(createLocation);
}

/** @returns {Promise<import('./schema.js').Location[]>} */
export async function fetchPublicMapLocations() {
  const raw = USE_API ? await http(apiPath("/public/map/locations")) : locationsSeed;
  return raw.map(createLocation);
}

/** @param {string} id @returns {Promise<import('./schema.js').Location|null>} */
export async function fetchLocation(id) {
  if (USE_API) {
    const raw = await http(apiPath(`/locations/${encodeURIComponent(id)}`));
    return raw ? createLocation(raw) : null;
  }
  const found = locationsSeed.find((l) => l.id === id);
  return found ? createLocation(found) : null;
}

/** @param {string} locationId @returns {Promise<import('./schema.js').Activity[]>} */
export async function fetchActivities(locationId) {
  const raw = USE_API
    ? await http(apiPath(`/locations/${encodeURIComponent(locationId)}/activities`))
    : activitiesSeed.filter((a) => a.locationId === locationId);
  return raw.map(createActivity);
}

/**
 * 读取全部活动，用于地图按省份汇总热度。
 * 后端模式优先复用已约定的 location 子路由，避免额外要求 /activities。
 * @param {string[]} [locationIds]
 * @returns {Promise<import('./schema.js').Activity[]>}
 */
export async function fetchAllActivities(locationIds = []) {
  if (USE_API) {
    const ids = Array.isArray(locationIds) ? locationIds.filter(Boolean) : [];
    if (ids.length) {
      const groups = await Promise.all(ids.map((id) => fetchActivities(id)));
      return groups.flat();
    }
    const raw = await http(apiPath("/activities"));
    return raw.map(createActivity);
  }
  return activitiesSeed.map(createActivity);
}

/**
 * 首页地图的公开活动热度与 hover 预览数据。
 * @returns {Promise<import('./schema.js').Activity[]>}
 */
export async function fetchPublicMapActivities() {
  const raw = USE_API ? await http(apiPath("/public/map/activities")) : activitiesSeed;
  return raw.map(createActivity);
}

/** @param {string} locationId @returns {Promise<import('./schema.js').Result[]>} */
export async function fetchResults(locationId) {
  const raw = USE_API
    ? await http(apiPath(`/locations/${encodeURIComponent(locationId)}/results`))
    : resultsSeed.filter((r) => r.locationId === locationId);
  return raw.map(createResult);
}

/**
 * 全部公开成果（成果库列表页用），按日期倒序。
 * @returns {Promise<import('./schema.js').Result[]>}
 */
export async function fetchAllResults() {
  const raw = USE_API ? await http(apiPath("/results")) : resultsSeed;
  return raw
    .map(createResult)
    .sort((a, b) => (a.date < b.date ? 1 : -1));
}

/** @param {string} id @returns {Promise<import('./schema.js').Result|null>} */
export async function fetchResult(id) {
  if (USE_API) {
    const raw = await http(apiPath(`/results/${encodeURIComponent(id)}`));
    return raw ? createResult(raw) : null;
  }
  const found = resultsSeed.find((r) => r.id === id);
  return found ? createResult(found) : null;
}

/**
 * 提交报名。后端模式 POST，本地模式只做校验并模拟成功。
 * @param {string} activityId
 * @param {Record<string,string>} payload
 */
export async function submitRegistration(activityId, payload) {
  if (USE_API) {
    return http(apiPath(`/activities/${encodeURIComponent(activityId)}/register`), {
      method: "POST",
      body: JSON.stringify(payload),
    });
  }
  await new Promise((r) => setTimeout(r, 400));
  return { ok: true, activityId, payload };
}

export { USE_API };
