// 单个省份：GeoJSON feature → THREE.Shape(含洞) → 平面 ShapeGeometry（不再挤出）
//   + 独立的边界 LineSegments。
// 旧版用 ExtrudeGeometry 对含大量微小岛屿环的 MultiPolygon 三角化不可靠，远看「细碎异常」；
// 改为 ShapeGeometry（平面三角化更稳）+ shoelace 面积过滤退化环（剔除远岛碎点）。
// 面材质复用原 perlin 揭示着色器（createFillMaterial）；省份本身不再参与拾取（点击目标改为针）。
import * as THREE from "three";
import { createFillMaterial, createBorderMaterial } from "../materials.js";

const DEFAULT_ACTIVITY_RAMP = {
  low: "#addf95",
  mid: "#3f9d57",
  high: "#075b34",
};
const DEFAULT_ACTIVITY_ALPHA = 0.92;
const DEFAULT_INACTIVE_ALPHA = 0.18;

function clamp01(v) {
  return Math.max(0, Math.min(1, v));
}

function activityIntensity(count, maxCount) {
  if (count <= 0) return 0;
  if (maxCount <= 1) return 0.62;
  const normalized = (count - 1) / Math.max(1, maxCount - 1);
  return 0.34 + 0.66 * Math.pow(clamp01(normalized), 0.72);
}

function interpolateRamp(stops, t) {
  const scaled = clamp01(t) * (stops.length - 1);
  const index = Math.min(stops.length - 2, Math.floor(scaled));
  const localT = scaled - index;
  return stops[index].clone().lerp(stops[index + 1], localT);
}

function mergeDefined(base = {}, patch = {}) {
  const merged = { ...base };
  for (const [key, value] of Object.entries(patch)) {
    if (value != null) merged[key] = value;
  }
  return merged;
}

function numericValue(value, fallback) {
  const n = Number.parseFloat(value);
  return Number.isFinite(n) ? n : fallback;
}

// shoelace 环面积（经纬度坐标系下的相对面积，仅用于比较大小/过滤碎环）。
function ringArea(ring) {
  let a = 0;
  for (let i = 0, n = ring.length, j = n - 1; i < n; j = i++) {
    a += (ring[j][0] + ring[i][0]) * (ring[j][1] - ring[i][1]);
  }
  return Math.abs(a) / 2;
}

// 把一个 polygon ring 数组（[[lng,lat],...]）投影成 THREE.Vector2 路径。
function ringToVec2(ring, project) {
  return ring.map(([lng, lat]) => {
    const [x, z] = project(lng, lat);
    return new THREE.Vector2(x, z);
  });
}

// 一个 Polygon = [outerRing, hole1, hole2, ...] -> THREE.Shape
function polygonToShape(polygon, project) {
  const outer = ringToVec2(polygon[0], project);
  const shape = new THREE.Shape(outer);
  for (let i = 1; i < polygon.length; i++) {
    shape.holes.push(new THREE.Path(ringToVec2(polygon[i], project)));
  }
  return shape;
}

export default class Province {
  /**
   * @param {Object} opts
   * @param {Object} opts.feature   GeoJSON feature
   * @param {Function} opts.project (lng,lat)->[x,z]
   * @param {Object} [opts.location] 关联的 Location（来自数据层）
   * @param {number} [opts.activityCount] 当前省份活动数量
   * @param {number} [opts.maxActivityCount] 全图省份活动数量最大值
   * @param {Object} opts.resources  { textures: { perlin, paper } }
   * @param {Object} [opts.theme]    { fillColor, borderColor, activityLow, activityMid, activityHigh, activityAlpha, inactiveAlpha }
   */
  constructor(opts) {
    this.feature = opts.feature;
    this.location = opts.location || null;
    this.activityCount = Math.max(0, opts.activityCount || 0);
    this.maxActivityCount = Math.max(0, opts.maxActivityCount || 0);
    this.name = opts.feature.properties.name;
    this.adcode = opts.feature.properties.adcode;
    this.container = new THREE.Group();
    this._hasActivity = this.activityCount > 0;
    this._themeColors = { ...(opts.theme || {}) };
    // 省份不再交互（点击目标是城市针），保留空数组兼容旧调用。
    this.interactiveMeshes = [];

    this._build(opts);
  }

  _build(opts) {
    const { feature, project, resources, theme } = opts;
    // 退化环过滤阈值（经纬度面积）：过大会吃掉海南/台湾岛，过小复现碎点。
    const areaEps = opts.areaEps != null ? opts.areaEps : 1e-4;

    const geom = feature.geometry;
    const polygons =
      geom.type === "MultiPolygon" ? geom.coordinates : [geom.coordinates];

    // 过滤退化环：外环点数<4 或面积过小 → 剔除（远岛碎点）。
    const shapes = [];
    const borderRings = [];
    for (const poly of polygons) {
      const outer = poly[0];
      if (!outer || outer.length < 4 || ringArea(outer) < areaEps) continue;
      shapes.push(polygonToShape(poly, project));
      // 边界：外环 + 各洞环都画线。
      for (const ring of poly) {
        if (ring.length < 2) continue;
        borderRings.push(ring);
      }
    }

    const fillColor = this._resolveBaseFillColor(theme);
    this._baseFillColor = fillColor.clone();
    this._baseFillAlpha = this._resolveBaseFillAlpha(theme);

    // 平面面几何（ShapeGeometry 三角化稳定，无挤出厚度）。
    const geo2d = new THREE.ShapeGeometry(shapes);
    geo2d.rotateX(Math.PI / 2); // XY 平面 → XZ 平面（保持 project() 的 z 方向，避免面相对边界/针脚镜像）
    this._assignPlanarUV(geo2d);

    this.fillMaterial = createFillMaterial({
      mask: opts.whiteMask,
      color: fillColor,
      alpha: this._baseFillAlpha,
      revealTexture: resources.textures.perlin,
      textureFrequency: new THREE.Vector2(2, 2),
      randomFrequency: new THREE.Vector2(8, 8),
    });

    this.mesh = new THREE.Mesh(geo2d, this.fillMaterial);
    this.mesh.renderOrder = 1;
    this.container.add(this.mesh);

    if (this._hasActivity) {
      const activityGeo = geo2d.clone();
      this.activityFillMaterial = createFillMaterial({
        mask: opts.whiteMask,
        color: this._resolveActivityFillColor(theme),
        alpha: this._resolveActivityFillAlpha(theme),
        revealTexture: resources.textures.perlin,
        textureFrequency: new THREE.Vector2(2, 2),
        randomFrequency: new THREE.Vector2(8, 8),
      });
      this.activityMesh = new THREE.Mesh(activityGeo, this.activityFillMaterial);
      this.activityMesh.position.y = 0.008;
      this.activityMesh.renderOrder = 3;
      this.container.add(this.activityMesh);
    }

    // 质心（label 锚点 + 相机取景兜底）。
    geo2d.computeBoundingBox();
    const bb = geo2d.boundingBox;
    this.centroid = new THREE.Vector3(
      (bb.min.x + bb.max.x) / 2,
      0,
      (bb.min.z + bb.max.z) / 2
    );

    // 边界线：把所有环坐标成对组成线段（含闭合段），合并为单个 LineSegments。
    this._buildBorder(borderRings, project, theme);
  }

  _buildBorder(rings, project, theme) {
    const borderLift = 0.018;
    const positions = [];
    for (const ring of rings) {
      for (let i = 0; i < ring.length; i++) {
        const a = ring[i];
        const b = ring[(i + 1) % ring.length];
        const [ax, az] = project(a[0], a[1]);
        const [bx, bz] = project(b[0], b[1]);
        positions.push(ax, borderLift, az, bx, borderLift, bz);
      }
    }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute(
      "position",
      new THREE.Float32BufferAttribute(positions, 3)
    );
    this.borderMaterial = createBorderMaterial({
      color: (theme && theme.borderColor) || "#2b2b2b",
    });
    this.borderLines = new THREE.LineSegments(geo, this.borderMaterial);
    this.borderLines.renderOrder = 4;
    this.container.add(this.borderLines);
  }

  _assignPlanarUV(geometry) {
    geometry.computeBoundingBox();
    const bb = geometry.boundingBox;
    const sizeX = bb.max.x - bb.min.x || 1;
    const sizeZ = bb.max.z - bb.min.z || 1;
    const pos = geometry.attributes.position;
    const uv = new Float32Array(pos.count * 2);
    for (let i = 0; i < pos.count; i++) {
      const x = pos.getX(i);
      const z = pos.getZ(i);
      uv[i * 2] = (x - bb.min.x) / sizeX;
      uv[i * 2 + 1] = (z - bb.min.z) / sizeZ;
    }
    geometry.setAttribute("uv", new THREE.BufferAttribute(uv, 2));
  }

  _resolveBaseFillColor(colors = {}) {
    const palette = mergeDefined(this._themeColors, colors);
    if (this.location && palette.projectFill) return new THREE.Color(palette.projectFill);
    return new THREE.Color(palette.fillColor || "#2b2b2b");
  }

  _resolveActivityFillColor(colors = {}) {
    const palette = mergeDefined(this._themeColors, colors);
    const stops = [
      new THREE.Color(palette.activityLow || DEFAULT_ACTIVITY_RAMP.low),
      new THREE.Color(palette.activityMid || DEFAULT_ACTIVITY_RAMP.mid),
      new THREE.Color(palette.activityHigh || DEFAULT_ACTIVITY_RAMP.high),
    ];
    const t = activityIntensity(this.activityCount, this.maxActivityCount);
    return interpolateRamp(stops, t);
  }

  _resolveBaseFillAlpha(colors = {}) {
    const palette = mergeDefined(this._themeColors, colors);
    return clamp01(
      numericValue(
        palette.inactiveAlpha,
        DEFAULT_INACTIVE_ALPHA
      )
    );
  }

  _resolveActivityFillAlpha(colors = {}) {
    const palette = mergeDefined(this._themeColors, colors);
    return clamp01(
      numericValue(
        palette.activityAlpha,
        DEFAULT_ACTIVITY_ALPHA
      )
    );
  }

  get revealUniforms() {
    const uniforms = [this.fillMaterial.uniforms.uRevealProgress];
    if (this.activityFillMaterial) {
      uniforms.push(this.activityFillMaterial.uniforms.uRevealProgress);
    }
    return uniforms;
  }

  /** 推进揭示进度（0..1）。 */
  setReveal(progress) {
    this.fillMaterial.uniforms.uRevealProgress.value = progress;
    if (this.activityFillMaterial) {
      this.activityFillMaterial.uniforms.uRevealProgress.value = progress;
    }
  }

  /**
   * 主题换色：面基色 + 边界色。
   * @param {Object} colors { fillColor?, borderColor?, activityLow?, activityMid?, activityHigh?, activityAlpha?, inactiveAlpha? }
   */
  setThemeColors(colors = {}) {
    this._themeColors = mergeDefined(this._themeColors, colors);
    this._baseFillColor = this._resolveBaseFillColor();
    this._baseFillAlpha = this._resolveBaseFillAlpha();
    this.fillMaterial.uniforms.uColor.value = this._baseFillColor.clone();
    this.fillMaterial.uniforms.uAlpha.value = this._baseFillAlpha;
    if (this.activityFillMaterial) {
      this.activityFillMaterial.uniforms.uColor.value =
        this._resolveActivityFillColor();
      this.activityFillMaterial.uniforms.uAlpha.value =
        this._resolveActivityFillAlpha();
    }
    if (colors.borderColor && this.borderMaterial) {
      this.borderMaterial.color.set(colors.borderColor);
    }
  }

  dispose() {
    this.mesh.geometry.dispose();
    this.fillMaterial.dispose();
    if (this.activityMesh) {
      this.activityMesh.geometry.dispose();
      this.activityFillMaterial.dispose();
    }
    if (this.borderLines) {
      this.borderLines.geometry.dispose();
      this.borderMaterial.dispose();
    }
  }
}
