// 普通管理后台的运营侧模拟数据：项目管理、首页地图配置。
// 上下架、上图与展示层编辑只改内存，刷新后还原。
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

/** 已发布、可策展上首页地图的项目（含图片池与展示覆盖层）。 */
export async function fetchPublishedProjects() {
  await delay();
  return clone(adminSeed.publishedProjects);
}

/** 保存单个项目的上图状态与展示覆盖层（模拟，仅回执）。 */
export async function saveProjectConfig(id, config = {}) {
  await delay(300);
  return { ok: true, id, onHomepage: !!config.onHomepage, display: config.display || null };
}
