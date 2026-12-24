// 首页地图数据刷新：公开地图数据变化时按最新数据重建地图，保持当前揭示状态。
import { fetchPublicMapActivities, fetchPublicMapLocations } from "../../data/api.js";
import ChinaMap from "../World/ChinaMap.js";

export function mapDataKey(locations, activities) {
  return JSON.stringify([locations, activities]);
}

export async function refreshPublicMapData(experience) {
  if (
    !experience.mounted
    || !experience.map
    || (!experience._mapFillRequested && !experience._mapContentRequested)
  ) {
    return false;
  }
  if (experience._refreshingMapData) return false;
  experience._refreshingMapData = true;
  try {
    const [locations, activities] = await Promise.all([
      fetchPublicMapLocations(),
      fetchPublicMapActivities(),
    ]);
    const signature = mapDataKey(locations, activities);
    if (signature === experience._mapDataSignature) return false;
    experience._mapDataSignature = signature;
    experience.locations = locations;
    experience.activities = activities;
    experience._setMapDataState({
      loading: false,
      empty: locations.length === 0,
      error: null,
    });
    experience._clearHoverPreview();
    const oldMap = experience.map;
    experience.scene.remove(oldMap.container);
    oldMap.destroy();
    const map = new ChinaMap({
      geo: experience.resources.items.geo,
      locations,
      activities,
      resources: experience.resources.items,
      camera: experience.camera,
      domElement: experience.canvas,
      onSelect: experience._onSelect || (() => {}),
      onHover: (payload) => experience._handleMapHover(payload),
      theme: experience._theme || {},
      particleCount: experience.sizes.width < 768 ? 220 : 460,
    });
    experience.map = map;
    experience.scene.add(map.container);
    if (experience._theme) map.setTheme(experience._theme);
    if (experience._mapContentRequested) map.showImmediate({ markers: true });
    else if (experience._mapFillRequested) map.showImmediate({ markers: false });
    return true;
  } catch (error) {
    console.warn("[Experience] 首页地图数据刷新失败。", error);
    return false;
  } finally {
    experience._refreshingMapData = false;
  }
}
