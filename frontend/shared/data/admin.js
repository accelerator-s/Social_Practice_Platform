// 普通管理后台的运营侧模拟数据：项目管理、首页地图配置。
// 上下架与展示切换只改内存，刷新后还原。
import adminSeed from "./seed/admin.json";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

/** 可管理的已上线项目列表（模拟）。 */
export async function fetchManagedProjects() {
  await delay();
  return clone(adminSeed.managedProjects);
}

/** 首页地图可配置省份（模拟）。 */
export async function fetchMapProvinces() {
  await delay();
  return clone(adminSeed.mapProvinces);
}
