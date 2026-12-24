// 中国地图世界：读取 GeoJSON + 项目列表，为每省构建 Province（省界底图），
// 把「项目 × 地点」按坐标聚合成坐标点（buildMapPoints），每个坐标点建一根针（Marker），
// 并叠加浅色粒子层。省份本身不交互；可点目标是坐标点针。初始首页只显示省界框架；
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
import { buildMapPoints, filterPointActivities } from "../../data/map-points.js";

// 省份热度：活动只记入其绑定地点所在的省（按省去重）；未绑定地点的活动不计入任何省。
function countActivitiesByProvince(projects = [], activities = []) {
  const locationsByProjectId = new Map();
  for (const project of projects || []) {
    if (!project || !project.id) continue;
    locationsByProjectId.set(project.id, project.locations || []);
  }

  const counts = new Map();
  for (const activity of activities || []) {
    if (!activity) continue;
    const locations = locationsByProjectId.get(activity.projectId);
    if (!locations) continue;
    const provinces = new Set();
    for (const seq of activity.locationSeqs || []) {
      const loc = locations[seq];
      if (loc && loc.province) provinces.add(loc.province);
    }
    for (const province of provinces) {
      counts.set(province, (counts.get(province) || 0) + 1);
    }
  }
  return counts;
}

function groupActivitiesByProject(activities = []) {
  const groups = new Map();
  for (const activity of activities || []) {
    if (!activity || !activity.projectId) continue;
    const list = groups.get(activity.projectId) || [];
    list.push(activity);
    groups.set(activity.projectId, list);
  }
  return groups;
}

export default class ChinaMap {
  /**
   * @param {Object} opts
   * @param {Object} opts.geo        China provinces GeoJSON
   * @param {Array}  opts.locations  Location[]（项目列表，来自数据层）
   * @param {Array}  [opts.activities] Activity[]（用于按省份汇总热度）
   * @param {Object} opts.resources  { textures }
   * @param {THREE.Camera} opts.camera
   * @param {HTMLElement} opts.domElement
   * @param {Function} [opts.onSelect] (point) => void
   * @param {Function} [opts.onHover]  ({ point, projects, activitiesByProjectId, activityCount, marker }) => void
   * @param {Object} [opts.theme]    { ink, paper, accent, fill, border, particle }
   * @param {number} [opts.particleCount]
   */
  constructor(opts) {
    this.container = new THREE.Group();
    this.provinces = [];
    this.markers = [];
    this.byProvinceName = new Map();
    this.markerByPointId = new Map();
    this.onSelect = opts.onSelect || (() => {});
    this.onHover = opts.onHover || (() => {});
    this.theme = opts.theme || {};
    this._opts = opts;
    this._introStarted = false;
    this._fillRevealed = false;
    this._markersDropped = false;
    this._markersInteractive = false;
    this._built = false;
    // 分帧构建：构造函数只返回，几何在空闲帧内分块创建，避免阻塞首页入场动画。
    this.ready = this._build(opts);
  }

  // 把一段同步工作切到下一帧前的空闲时段执行；无 rIC 时退回 rAF。
  _yield() {
    return new Promise((resolve) => {
      if (typeof requestIdleCallback === "function") {
        requestIdleCallback(() => resolve(), { timeout: 48 });
      } else if (typeof requestAnimationFrame === "function") {
        requestAnimationFrame(() => resolve());
      } else {
        setTimeout(resolve, 0);
      }
    });
  }

  async _build(opts) {
    const { geo, locations, activities, resources, camera, domElement } = opts;
    const whiteMask = createWhiteTexture();

    const projection = createProjection(geo, { scale: 10 });
    this.projection = projection;

    const locByProvince = new Map();
    for (const project of locations || []) {
      for (const loc of (project && project.locations) || []) {
        if (loc && loc.province && !locByProvince.has(loc.province)) {
          locByProvince.set(loc.province, project);
        }
      }
    }
    this.activitiesByProjectId = groupActivitiesByProject(activities);
    const activityCounts = countActivitiesByProvince(locations, activities);
    const maxActivityCount = Math.max(0, ...activityCounts.values());

    const provinceTheme = {
      fillColor: this.theme.fill,
      projectFill: this.theme.projectFill,
      borderColor: this.theme.border,
      activityLow: this.theme.activityLow,
      activityMid: this.theme.activityMid,
      activityHigh: this.theme.activityHigh,
      activityAlpha: this.theme.activityAlpha,
      inactiveAlpha: this.theme.inactiveAlpha,
    };

    this.backdrop = new MapBackdrop(this.theme);
    this.container.add(this.backdrop.container);

    // 省份分块构建：每块构建若干省后让出主线程一帧，保证入场动画丝滑。
    const features = geo.features.filter(
      (f) => f.properties && f.properties.name
    );
    const PROVINCE_CHUNK = 4;
    for (let i = 0; i < features.length; i++) {
      const feature = features[i];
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
      province.setReveal(0);
      this.provinces.push(province);
      this.byProvinceName.set(feature.properties.name, province);
      this.container.add(province.container);
      if ((i + 1) % PROVINCE_CHUNK === 0 && i + 1 < features.length) {
        await this._yield();
        if (this._destroyed) return;
      }
    }

    // 地图整体居中：用所有 province 的包围盒。
    const box = new THREE.Box3().setFromObject(this.container);
    const center = box.getCenter(new THREE.Vector3());
    this.container.position.x -= center.x;
    this.container.position.z -= center.z;

    await this._yield();
    if (this._destroyed) return;

    // 坐标点标记针：项目地点按坐标聚合，每个坐标点一根针（含 canvas 文字纹理，分块）。
    const points = buildMapPoints(locations);
    this.points = points;
    const MARKER_CHUNK = 3;
    for (let i = 0; i < points.length; i++) {
      const point = points[i];
      const marker = new Marker({
        point,
        labelText: this._pointLabelText(point),
        project: projection.project,
        theme: {
          ink: this.theme.ink,
          paper: this.theme.paper,
          accent: this.theme.accent || point.pencilColor,
          pulse: this.theme.pulse,
        },
      });
      marker.setIntroHidden();
      this.markers.push(marker);
      this.markerByPointId.set(point.id, marker);
      this.container.add(marker.container);
      if ((i + 1) % MARKER_CHUNK === 0 && i + 1 < points.length) {
        await this._yield();
        if (this._destroyed) return;
      }
    }

    await this._yield();
    if (this._destroyed) return;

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
      if (m.point) this.onSelect(m.point);
    });

    this._built = true;
    // 构建期间若已收到换色请求，构建完成后补做（在最新主题上重绘）。
    if (this._pendingTheme) {
      this.setTheme(this._pendingTheme);
      this._pendingTheme = null;
    }
  }

  // 针顶只标地名，项目名留给 hover 小卡和停靠面板；多项目点附数量。
  _pointLabelText(point) {
    if (point.projects.length > 1) {
      return `${point.mapLabel} · ${point.projects.length}`;
    }
    return point.mapLabel;
  }

  _emitHover(marker) {
    if (!marker || !marker.point) {
      this.onHover(null);
      return;
    }
    const point = marker.point;
    const activitiesByProjectId = {};
    let activityCount = 0;
    for (const project of point.projects) {
      const list = filterPointActivities(
        point,
        project.id,
        this.activitiesByProjectId.get(project.id) || []
      );
      activitiesByProjectId[project.id] = list;
      activityCount += list.length;
    }
    this.onHover({
      point,
      projects: point.projects,
      activitiesByProjectId,
      activityCount,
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

  /** 后台数据刷新重建地图时直接显示当前状态，跳过入场动画。 */
  showImmediate({ markers = true } = {}) {
    const apply = () => {
      if (this._destroyed) return;
      for (const p of this.provinces) p.setReveal(1);
      this._fillRevealed = true;
      this._setAmbientProgress(1, true);
      if (!markers) return;
      for (const m of this.markers) m.showImmediate();
      this._markersDropped = true;
      this._markersInteractive = true;
    };
    if (!this._built) return this.ready.then(apply);
    apply();
    return Promise.resolve();
  }

  revealFill() {
    // 几何仍在分帧构建：等构建完成后再执行揭示，避免对半成品动画。
    if (!this._built) {
      return this.ready.then(() => this.revealFill());
    }
    if (this._fillRevealed) return Promise.resolve();
    if (this._fillPromise) return this._fillPromise;
    this._introStarted = true;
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
    if (!this._built) {
      return this.ready.then(() => this.dropMarkers());
    }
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
        resolve();
      });
    });

    return this._markersPromise;
  }

  /**
   * 主题换色：扇出到省份面/边界、针、标签、粒子。
   * @param {Object} colors { ink, paper, accent, fill, border, particle }
   */
  setTheme(colors = {}) {
    this.theme = { ...this.theme, ...colors };
    // 构建尚未完成：已建对象先就地换色，剩余对象会用最新 this.theme 构建，
    // 同时记下完整主题，构建结束后再统一重绘一次确保一致。
    if (!this._built) this._pendingTheme = { ...this.theme };
    for (const p of this.provinces) {
      p.setThemeColors({
        fillColor: colors.fill,
        projectFill: colors.projectFill,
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
        accent: colors.accent || m.point.pencilColor,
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

  /** 视口变化时同步刷新粒子和针顶文字。 */
  refreshViewportScale() {
    if (this.particles) this.particles.refreshViewportScale();
    for (const marker of this.markers) marker.sizeLabel();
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
    this._destroyed = true;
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
