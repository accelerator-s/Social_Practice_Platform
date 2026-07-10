// 普通管理后台的运营侧数据：项目管理、首页地图配置。
// USE_API=true 走后端 /api/admin/projects；false 读 seed，改动只在内存，刷新还原。
import adminSeed from "./seed/admin.json";
import { USE_API, apiPath, http } from "./http-client.js";

function delay(ms = 400) {
  return new Promise((r) => setTimeout(r, ms));
}

function clone(obj) {
  return JSON.parse(JSON.stringify(obj));
}

/** 可管理的已上线项目列表。 */
export async function fetchManagedProjects() {
  if (USE_API) return http(apiPath("/admin/projects/managed"));
  await delay();
  return clone(adminSeed.managedProjects);
}

/** 已发布、可策展上首页地图的项目（含图片池与展示覆盖层）。 */
export async function fetchPublishedProjects() {
  if (USE_API) return http(apiPath("/admin/projects/published"));
  await delay();
  return clone(adminSeed.publishedProjects);
}

/** 保存单个项目的上图状态与展示覆盖层。 */
export async function saveProjectConfig(id, config = {}) {
  if (USE_API) {
    const resp = await http(apiPath(`/admin/projects/published/${encodeURIComponent(id)}/config`), {
      method: "PUT",
      body: JSON.stringify({ onHomepage: !!config.onHomepage, display: config.display || null }),
    });
    return { ok: true, id: resp.id, onHomepage: resp.onHomepage, display: resp.display };
  }
  await delay(300);
  return { ok: true, id, onHomepage: !!config.onHomepage, display: config.display || null };
}
