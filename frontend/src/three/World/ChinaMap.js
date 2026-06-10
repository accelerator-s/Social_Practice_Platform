// 中国地图世界 —— 读取 GeoJSON + Location 列表，为每省构建 Province（省界底图），
// 为每个带 centroid 的 Location 构建一根城市标记针（Marker），并叠加浅色粒子层。
// 省份本身不交互；可点目标是城市针。初始首页只显示省界框架；
// 进入地图后再执行省份 perlin 填充揭示，最后让文字针落下并开启拾取。
import * as THREE from "three";
import gsap from "gsap";
import Province from "./Province.js";
import Marker from "./Marker.js";
import Particles from "./Particles.js";
import MapBackdrop from "./MapBackdrop.js";
import Raycaster from "./Raycaster.js";
import { createProjection } from "./projection.js";
import { createWhiteTexture } from "../materials.js";
import { selectPreviewActivity } from "../../data/media.js";

function countActivitiesByProvince(locations = [], activities = []) {
  const locById = new Map();
  for (const loc of locations || []) {
    if (loc && loc.id) locById.set(loc.id, loc);
  }

  const counts = new Map();
  for (const activity of activities || []) {
    const loc = activity && locById.get(activity.locationId);
    if (!loc || !loc.province) continue;
    counts.set(loc.province, (counts.get(loc.province) || 0) + 1);
  }
  return counts;
}

function groupActivitiesByLocation(activities = []) {
  const groups = new Map();
  for (const activity of activities || []) {
    if (!activity || !activity.locationId) continue;
    const list = groups.get(activity.locationId) || [];
    list.push(activity);
    groups.set(activity.locationId, list);
  }
  return groups;
}

export default class ChinaMap {
  /**
   * @param {Object} opts
   * @param {Object} opts.geo        China provinces GeoJSON
   * @param {Array}  opts.locations  Location[]（来自数据层）
   * @param {Array}  [opts.activities] Activity[]（用于按省份汇总热度）
   * @param {Object} opts.resources  { textures }
   * @param {THREE.Camera} opts.camera
   * @param {HTMLElement} opts.domElement
   * @param {Function} [opts.onSelect] (location) => void
   * @param {Function} [opts.onHover]  ({ location, activity, activityCount, hasMoreActivities, marker }) => void
   * @param {Object} [opts.theme]    { ink, paper, accent, fill, border, particle }
   * @param {number} [opts.particleCount]
   */
  constructor(opts) {
    this.container = new THREE.Group();
    this.provinces = [];
    this.markers = [];
    this.byProvinceName = new Map();
    this.markerByLocationId = new Map();
    this.onSelect = opts.onSelect || (() => {});
    this.onHover = opts.onHover || (() => {});
    this.theme = opts.theme || {};
    this._opts = opts;
    this._introStarted = false;
    this._revealDone = false;
    this._fillRevealed = false;
    this._markersDropped = false;
    this._markersInteractive = false;
    this._build(opts);
  }

  _build(opts) {
    const { geo, locations, activities, resources, camera, domElement } = opts;
    const whiteMask = createWhiteTexture();

    const projection = createProjection(geo, { scale: 10 });
    this.projection = projection;

    const locByProvince = new Map();
    for (const loc of locations || []) {
      if (loc && loc.province && !locByProvince.has(loc.province)) {
        locByProvince.set(loc.province, loc);
      }
    }
    this.activitiesByLocationId = groupActivitiesByLocation(activities);
    const activityCounts = countActivitiesByProvince(locations, activities);
    const maxActivityCount = Math.max(0, ...activityCounts.values());

    const provinceTheme = {
      fillColor: this.theme.fill,
      borderColor: this.theme.border,
      activityLow: this.theme.activityLow,
      activityMid: this.theme.activityMid,
      activityHigh: this.theme.activityHigh,
      activityAlpha: this.theme.activityAlpha,
      inactiveAlpha: this.theme.inactiveAlpha,
    };

    this.backdrop = new MapBackdrop(this.theme);
    this.container.add(this.backdrop.container);

    for (const feature of geo.features) {
      // 跳过空 name 要素（南海诸岛碎点），它们投影后是远处碎片。
      if (!feature.properties || !feature.properties.name) continue;
      const location = locByProvince.get(feature.properties.name) || null;
      const province = new Province({
        feature,
        project: projection.project,
        location,
        activityCount: activityCounts.get(feature.properties.name) || 0,
        maxActivityCount,
        resources,
        whiteMask,
        theme: provinceTheme,
      });
      this.provinces.push(province);
      this.byProvinceName.set(feature.properties.name, province);
      this.container.add(province.container);
    }

    // 地图整体居中：用所有 province 的包围盒。
    const box = new THREE.Box3().setFromObject(this.container);
    const center = box.getCenter(new THREE.Vector3());
    this.container.position.x -= center.x;
    this.container.position.z -= center.z;

    // 城市标记针：每个带 centroid 的 Location 一根针。
    for (const loc of locations || []) {
      if (!loc.centroid || loc.centroid.length < 2) continue;
      const marker = new Marker({
        location: loc,
        project: projection.project,
        theme: {
          ink: this.theme.ink,
          paper: this.theme.paper,
          accent: this.theme.accent || loc.pencilColor,
          pulse: this.theme.pulse,
        },
      });
      this.markers.push(marker);
      this.markerByLocationId.set(loc.id, marker);
      this.container.add(marker.container);
    }

    // 浅色粒子层。
    this.particles = new Particles({
      count: opts.particleCount != null ? opts.particleCount : 600,
      color: this.theme.particle || "#438f67",
      accentColor: this.theme.accent || this.theme.particle || "#217a4d",
    });
    this.container.add(this.particles.container);

    this._setFrameworkOnly();

    // 拾取：命中城市针（不可见命中柱）。
    this.raycaster = new Raycaster({
      camera,
      domElement,
      getMeshes: () =>
        this._markersInteractive
          ? this.markers.flatMap((m) => m.interactiveMeshes)
          : [],
    });
    this.raycaster.on("enter", (m) => {
      m.setHover(true);
      this._hoverMarker = m;
      this._emitHover(m);
    });
    this.raycaster.on("leave", (m) => {
      m.setHover(false);
      if (this._hoverMarker === m) this._hoverMarker = null;
      this.onHover(null);
    });
    this.raycaster.on("click", (m) => {
      if (m.location) this.onSelect(m.location);
    });
  }

  _emitHover(marker) {
    if (!marker || !marker.location) {
      this.onHover(null);
      return;
    }
    const activities = this.activitiesByLocationId.get(marker.location.id) || [];
    const activity = selectPreviewActivity(activities);
    if (!activity) {
      this.onHover(null);
      return;
    }
    this.onHover({
      location: marker.location,
      activity,
      activities,
      activityCount: activities.length,
      hasMoreActivities: activities.length > 1,
      marker,
    });
  }

  _setAmbientProgress(progress, forceVisible = false) {
    const t = Math.max(0, Math.min(1, progress));
    const visible = forceVisible || t > 0.001;
    if (this.backdrop) {
      this.backdrop.container.visible = visible;
      this.backdrop.setOpacity(t);
    }
    if (this.particles) {
      this.particles.container.visible = visible;
      this.particles.setOpacity(t);
    }
  }

  _setFrameworkOnly() {
    this._markersInteractive = false;
    for (const p of this.provinces) p.setReveal(0);
    for (const m of this.markers) m.setIntroHidden();
    this._setAmbientProgress(0, false);
  }

  revealFill() {
    if (this._fillRevealed) return Promise.resolve();
    if (this._fillPromise) return this._fillPromise;
    this._introStarted = true;
    this._revealDone = false;
    this._markersInteractive = false;
    if (this._fillTl) this._fillTl.kill();

    const fillUniforms = this.provinces.flatMap((p) => p.revealUniforms);
    const ambient = { progress: 0 };
    this._setAmbientProgress(0, true);

    this._fillPromise = new Promise((resolve) => {
      this._fillTl = gsap.timeline({
        onComplete: () => {
          this._fillRevealed = true;
          this._fillPromise = null;
          this._setAmbientProgress(1, true);
          resolve();
        },
      });
      this._fillTl.to(
        ambient,
        {
          progress: 1,
          duration: 0.85,
          ease: "power2.out",
          onUpdate: () => this._setAmbientProgress(ambient.progress, true),
        },
        0
      );
      this._fillTl.to(
        fillUniforms,
        {
          value: 1,
          duration: 1.65,
          ease: "power2.out",
          stagger: 0.015,
        },
        0
      );
    });

    return this._fillPromise;
  }

  dropMarkers() {
    if (this._markersDropped) return Promise.resolve();
    if (this._markersPromise) return this._markersPromise;
    this._markersInteractive = false;

    this._markersPromise = new Promise((resolve) => {
      const markerStart = 0.56;
      this.markers.forEach((m, i) => m.dropIn(markerStart + i * 0.14));
      const markerDuration = this.markers.length
        ? markerStart + (this.markers.length - 1) * 0.14 + 0.62
        : 0;
      this._markersDoneCall = gsap.delayedCall(markerDuration, () => {
        this._markersInteractive = true;
        this._markersDropped = true;
        this._markersPromise = null;
        this._markersDoneCall = null;
        this._revealDone = true;
        if (this._onRevealDone) this._onRevealDone();
        resolve();
      });
    });

    return this._markersPromise;
  }

  revealContent() {
    return this.revealFill().then(() => this.dropMarkers());
  }

  /** 注册「揭示完成」回调（封面标题退场触发）。 */
  onRevealDone(fn) {
    this._onRevealDone = fn;
    if (this._revealDone) fn();
  }

  /**
   * 主题换色：扇出到省份面/边界、针、标签、粒子。
   * @param {Object} colors { ink, paper, accent, fill, border, particle }
   */
  setTheme(colors = {}) {
    this.theme = { ...this.theme, ...colors };
    for (const p of this.provinces) {
      p.setThemeColors({
        fillColor: colors.fill,
        borderColor: colors.border,
        activityLow: colors.activityLow,
        activityMid: colors.activityMid,
        activityHigh: colors.activityHigh,
        activityAlpha: colors.activityAlpha,
        inactiveAlpha: colors.inactiveAlpha,
      });
    }
    for (const m of this.markers) {
      m.setTheme({
        ink: colors.ink,
        paper: colors.paper,
        accent: colors.accent || m.location.pencilColor,
        pulse: colors.pulse,
      });
    }
    if (this.backdrop) this.backdrop.setTheme(colors);
    if (this.particles && colors.particle) {
      this.particles.setColor(colors.particle);
    }
    if (this.particles && (colors.accent || colors.particle)) {
      this.particles.setAccentColor(colors.accent || colors.particle);
    }
  }

  /** 注入拖动冲量给粒子（来自 OrbitControls）。 */
  applyDrag(dx, dz, strength) {
    if (this.particles) this.particles.applyDrag(dx, dz, strength);
  }

  /** 桌面鼠标在世界坐标下的地图平面位置，转成本地图层坐标给粒子。 */
  setPointerWorld(worldPoint) {
    if (!this.particles || !worldPoint) return;
    const local = this.container.worldToLocal(worldPoint.clone());
    this.particles.setPointer(local, true);
  }

  clearPointer() {
    if (this.particles) this.particles.clearPointer();
  }

  /** 逐帧更新。elapsed 毫秒。 */
  update(elapsed, dtMs) {
    const dt = (dtMs != null ? dtMs : 16) * 0.001;
    if (this.particles) this.particles.update(dt);
    for (const m of this.markers) m.update();
  }

  destroy() {
    this.onHover(null);
    if (this._fillTl) this._fillTl.kill();
    if (this._markersDoneCall) this._markersDoneCall.kill();
    if (this.raycaster) this.raycaster.destroy();
    for (const p of this.provinces) p.dispose();
    for (const m of this.markers) m.dispose();
    if (this.particles) this.particles.dispose();
    if (this.backdrop) this.backdrop.dispose();
  }
}
