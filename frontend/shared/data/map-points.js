// 坐标点聚合：把「项目 × 地点」摊平成地图上的坐标点桶，同一坐标只建一根针。
import { shortAdministrativeName } from "./schema.js";

// key 精度 toFixed(4)（约 11m）：合并同一地点的选点抖动，不误并相邻场地。
export function pointKeyOf(centroid) {
  if (!Array.isArray(centroid) || centroid.length < 2) return "";
  const lng = Number(centroid[0]);
  const lat = Number(centroid[1]);
  if (!Number.isFinite(lng) || !Number.isFinite(lat)) return "";
  return `${lng.toFixed(4)},${lat.toFixed(4)}`;
}

/**
 * @param {Array} projects Location[]（项目，含 locations 地点数组）
 * @returns {Array} [{ id, centroid, province, city, address, mapLabel, pencilColor, projects, metaByProjectId }]
 */
export function buildMapPoints(projects = []) {
  const byKey = new Map();
  for (const project of projects || []) {
    if (!project) continue;
    (project.locations || []).forEach((loc, seq) => {
      const key = pointKeyOf(loc && loc.centroid);
      if (!key) return;
      let point = byKey.get(key);
      if (!point) {
        point = {
          id: key,
          centroid: [Number(loc.centroid[0]), Number(loc.centroid[1])],
          province: loc.province || "",
          city: loc.city || "",
          address: loc.address || "",
          mapLabel:
            shortAdministrativeName(loc.city || loc.province) || "实践地点",
          pencilColor: project.pencilColor,
          projects: [],
          // 每个项目落进该桶的地点下标与展示图（同桶多地点取首个非空图）。
          metaByProjectId: {},
        };
        byKey.set(key, point);
      }
      // 同一项目的多个地点落进同一桶时只记一次。
      if (!point.projects.some((p) => p.id === project.id)) {
        point.projects.push(project);
      }
      const meta = point.metaByProjectId[project.id] ||
        (point.metaByProjectId[project.id] = { seqs: [], image: "" });
      meta.seqs.push(seq);
      if (!meta.image && loc.image) meta.image = loc.image;
    });
  }
  return [...byKey.values()];
}

/**
 * 针上的活动过滤：只保留绑定了该坐标点任一地点下标的活动；
 * 未绑定地点的活动不出现在任何针上（业务决策，不做兜底）。
 */
export function filterPointActivities(point, projectId, activities = []) {
  const meta = point && point.metaByProjectId && point.metaByProjectId[projectId];
  const seqs = meta ? meta.seqs : [];
  return (activities || []).filter((activity) => {
    if (!activity || activity.projectId !== projectId) return false;
    const bound = Array.isArray(activity.locationSeqs) ? activity.locationSeqs : [];
    return bound.some((seq) => seqs.includes(seq));
  });
}
