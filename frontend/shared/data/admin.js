// 普通管理后台的运营侧数据：项目管理、首页地图配置，走后端 /api/admin/projects。
import { apiPath, http } from "./http-client.js";

/** 可管理的已上线项目列表。 */
export async function fetchManagedProjects() {
  return http(apiPath("/admin/projects/managed"));
}

/** 更新已发布项目的上下架状态。 */
export async function setManagedProjectStatus(id, status) {
  return http(apiPath(`/admin/projects/managed/${encodeURIComponent(id)}/status`), {
    method: "PUT",
    body: JSON.stringify({ status }),
  });
}

/** 已发布、可策展上首页地图的项目（含图片池与展示覆盖层）。 */
export async function fetchPublishedProjects() {
  return http(apiPath("/admin/projects/published"));
}

/** 保存单个项目的上图状态与展示覆盖层。 */
export async function saveProjectConfig(id, config = {}) {
  const resp = await http(apiPath(`/admin/projects/published/${encodeURIComponent(id)}/config`), {
    method: "PUT",
    body: JSON.stringify({ onHomepage: !!config.onHomepage, display: config.display || null }),
  });
  return { ok: true, id: resp.id, onHomepage: resp.onHomepage, display: resp.display };
}

function locationImagePath(id, seq) {
  return apiPath(
    `/admin/projects/published/${encodeURIComponent(id)}/locations/${encodeURIComponent(seq)}/image`
  );
}

/** 从项目图池挑一张作为地点展示图，返回更新后的项目（含 locations）。 */
export async function pickLocationImage(id, seq, imageId) {
  return http(locationImagePath(id, seq), {
    method: "PUT",
    body: JSON.stringify({ imageId }),
  });
}

/** 上传新图作为地点展示图。 */
export async function uploadLocationImage(id, seq, file) {
  const form = new FormData();
  form.append("image", file);
  return http(locationImagePath(id, seq), { method: "PUT", body: form });
}

/** 清除地点展示图，回退到活动图/项目图候选链。 */
export async function clearLocationImage(id, seq) {
  return http(locationImagePath(id, seq), { method: "DELETE" });
}
