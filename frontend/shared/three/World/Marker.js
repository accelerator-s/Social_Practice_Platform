// 城市标记针：按坐标点（point.centroid）放一根立体竖线 + 针顶 3D 标签（Sprite billboard）。
// 一个坐标点一根针；同点多项目时由 ChinaMap 聚合后传入统一的 labelText。
// 竖线用 Cylinder（MeshBasicMaterial，场景无灯）；标签用 canvas 纹理 Sprite（中文，立体阴影）；
// 拾取用不可见粗命中柱（细线难点中），userData.marker=this。
import * as THREE from "three";
import gsap from "gsap";
import { createMarkerMaterial } from "../materials.js";
import { makeLabelCanvasTexture } from "./labelTexture.js";

const PIN_HEIGHT = 0.7; // 竖线长度（适中）
const PIN_RADIUS = 0.012;
const LABEL_GAP = 0.16; // 针顶到标签的间距
const HIT_RADIUS = 0.09; // 不可见命中柱半径
const SHADOW_OPACITY = 0.22;
const PULSE_OPACITY = 0.24;
const BASE_OPACITY = 0.92;

export default class Marker {
  /**
   * @param {Object} opts
   * @param {Object} opts.point     聚合坐标点（含 centroid [lng,lat] 与 projects）
   * @param {string} [opts.labelText] 针顶标签文字
   * @param {Function} opts.project (lng,lat)->[x,z]
   * @param {Object} [opts.theme]   { ink, paper, accent }
   */
  constructor(opts) {
    this.point = opts.point;
    this.labelText = opts.labelText || this.point.mapLabel || "实践地点";
    this.project = opts.project;
    this.theme = opts.theme || {};
    this.container = new THREE.Group();
    this._hover = false;

    this._build();
  }

  _build() {
    const [x, z] = this.project(
      this.point.centroid[0],
      this.point.centroid[1]
    );
    this._base = new THREE.Vector3(x, 0, z);
    this.container.position.set(x, 0, z);

    const accent =
      this.theme.accent || this.point.pencilColor || "#007b23";
    const pulse = this.theme.pulse || "#4d9d6d";

    // 竖线（圆柱），底端在 y=0，向上生长。
    const cylGeo = new THREE.CylinderGeometry(
      PIN_RADIUS,
      PIN_RADIUS,
      PIN_HEIGHT,
      8
    );
    this.pinMaterial = createMarkerMaterial({ color: accent });
    this.pin = new THREE.Mesh(cylGeo, this.pinMaterial);
    this.pin.position.y = PIN_HEIGHT / 2;
    this.pin.renderOrder = 10;
    this.container.add(this.pin);

    // 地面投影：给竖线一个明确落点，避免针脚悬浮。
    const shadowGeo = new THREE.CircleGeometry(0.11, 32);
    shadowGeo.rotateX(-Math.PI / 2);
    this.shadowMaterial = createMarkerMaterial({ color: pulse, opacity: SHADOW_OPACITY });
    this.shadowDot = new THREE.Mesh(shadowGeo, this.shadowMaterial);
    this.shadowDot.position.y = 0.004;
    this.shadowDot.renderOrder = 8;
    this.container.add(this.shadowDot);

    const pulseGeo = new THREE.RingGeometry(0.14, 0.18, 48);
    pulseGeo.rotateX(-Math.PI / 2);
    this.pulseMaterial = createMarkerMaterial({ color: pulse, opacity: PULSE_OPACITY });
    this.pulseRing = new THREE.Mesh(pulseGeo, this.pulseMaterial);
    this.pulseRing.position.y = 0.006;
    this.pulseRing.renderOrder = 8;
    this.container.add(this.pulseRing);

    // 基座小圆点。
    const baseGeo = new THREE.CircleGeometry(0.045, 20);
    baseGeo.rotateX(-Math.PI / 2);
    this.baseMaterial = createMarkerMaterial({ color: pulse, opacity: BASE_OPACITY });
    this.baseDot = new THREE.Mesh(baseGeo, this.baseMaterial);
    this.baseDot.position.y = 0.002;
    this.baseDot.renderOrder = 9;
    this.container.add(this.baseDot);

    // 针顶 3D 标签（Sprite 自动 billboard）。
    this._buildLabel();

    // 不可见命中柱（细线难点中，用粗柱覆盖整根针 + 标签高度）。
    const hitGeo = new THREE.CylinderGeometry(
      HIT_RADIUS,
      HIT_RADIUS,
      PIN_HEIGHT + 0.4,
      6
    );
    const hitMat = new THREE.MeshBasicMaterial({
      colorWrite: false,
      depthWrite: false,
      transparent: true,
      opacity: 0,
    });
    this.hitMesh = new THREE.Mesh(hitGeo, hitMat);
    this.hitMesh.position.y = (PIN_HEIGHT + 0.4) / 2;
    this.hitMesh.userData.marker = this;
    this.container.add(this.hitMesh);
    this.interactiveMeshes = [this.hitMesh];
  }

  _buildLabel() {
    const tex = makeLabelCanvasTexture(this.labelText, {
      ink: this.theme.ink,
      paper: this.theme.paper,
    });
    const mat = new THREE.SpriteMaterial({
      map: tex,
      transparent: true,
      depthTest: true,
      depthWrite: false,
    });
    const sprite = new THREE.Sprite(mat);
    this._labelBaseScale = new THREE.Vector3();
    sprite.position.y = PIN_HEIGHT + LABEL_GAP;
    sprite.renderOrder = 11;
    sprite.material.opacity = 0;
    this.label = sprite;
    this.sizeLabel();
    this.container.add(sprite);
  }

  sizeLabel() {
    const { width, height } = this.label.material.map.image;
    const ratio = width / height;
    const h = Math.min(window.innerWidth < 768 ? 0.55 : 0.44, 1.85 / ratio);
    this._labelBaseScale.set(h * ratio, h, 1);
    this.label.scale.copy(this._labelBaseScale);
    if (this._hover) {
      this.label.scale.x *= 1.12;
      this.label.scale.y *= 1.12;
    }
  }

  /** hover：提亮针 + 标签放大 + 针微升。 */
  setHover(on) {
    this._hover = on;
    const targetY = on ? 0.06 : 0;
    gsap.to(this.pin.position, {
      y: PIN_HEIGHT / 2 + targetY,
      duration: 0.25,
      ease: "power2.out",
    });
    gsap.to(this.label.scale, {
      x: this._labelBaseScale.x * (on ? 1.12 : 1),
      y: this._labelBaseScale.y * (on ? 1.12 : 1),
      duration: 0.25,
      ease: "power2.out",
    });
    this.pinMaterial.opacity = 1;
  }

  /** 主题换色：重着色针 + 重绘标签纹理。 */
  setTheme(theme = {}) {
    this.theme = { ...this.theme, ...theme };
    const accent =
      this.theme.accent || this.point.pencilColor || "#007b23";
    const pulse = this.theme.pulse || "#4d9d6d";
    this.pinMaterial.color.set(accent);
    this.baseMaterial.color.set(pulse);
    this.shadowMaterial.color.set(pulse);
    this.pulseMaterial.color.set(pulse);
    // 重绘标签纹理。
    const oldTex = this.label.material.map;
    this.label.material.map = makeLabelCanvasTexture(this.labelText, {
      ink: this.theme.ink,
      paper: this.theme.paper,
    });
    this.label.material.needsUpdate = true;
    this.sizeLabel();
    if (oldTex) oldTex.dispose();
  }

  _killTweens() {
    if (this._pulseTween) this._pulseTween.kill();
    if (this._pulseOpacityTween) this._pulseOpacityTween.kill();
    if (this._pulseStartCall) this._pulseStartCall.kill();
    this._pulseTween = null;
    this._pulseOpacityTween = null;
    this._pulseStartCall = null;
    gsap.killTweensOf(this.container.position);
    gsap.killTweensOf(this.pin.scale);
    gsap.killTweensOf(this.pinMaterial);
    gsap.killTweensOf(this.baseDot.scale);
    gsap.killTweensOf(this.baseMaterial);
    gsap.killTweensOf(this.shadowDot.scale);
    gsap.killTweensOf(this.shadowMaterial);
    gsap.killTweensOf(this.pulseRing.scale);
    gsap.killTweensOf(this.pulseMaterial);
    gsap.killTweensOf(this.label.material);
  }

  /** 首页初始态：地图只保留省界框架，marker 全部隐藏且不可拾取。 */
  setIntroHidden() {
    this._killTweens();
    this.container.visible = false;
    this.container.position.y = 0;
    this.pin.scale.y = 1;
    this.pinMaterial.opacity = 0;
    this.baseDot.scale.set(0, 0, 0);
    this.shadowDot.scale.set(0, 0, 0);
    this.pulseRing.scale.set(0, 0, 0);
    this.pulseMaterial.opacity = 0;
    this.baseMaterial.opacity = 0;
    this.shadowMaterial.opacity = 0;
    this.label.material.opacity = 0;
    this.hitMesh.visible = false;
  }

  /** 后台数据刷新重建地图时直接显示最终态，不重播入场动画。 */
  showImmediate() {
    this._killTweens();
    this.container.visible = true;
    this.container.position.y = 0;
    this.hitMesh.visible = true;
    this.pin.scale.y = 1;
    this.pinMaterial.opacity = 1;
    this.label.material.opacity = 1;
    this.baseDot.scale.set(1, 1, 1);
    this.shadowDot.scale.set(1, 1, 1);
    this.baseMaterial.opacity = BASE_OPACITY;
    this.shadowMaterial.opacity = SHADOW_OPACITY;
    this._startPulse();
  }

  /** 入场：整根文字针从上方落下，落地后再点亮基座与脉冲。 */
  dropIn(delay = 0) {
    this._killTweens();
    this.container.visible = true;
    this.container.position.y = 0.95;
    this.hitMesh.visible = false;
    this.pin.scale.y = 1;
    this.pinMaterial.opacity = 0;
    this.baseMaterial.opacity = 0;
    this.shadowMaterial.opacity = 0;
    this.pulseMaterial.opacity = 0;
    this.label.material.opacity = 0;
    this.baseDot.scale.set(0, 0, 0);
    this.shadowDot.scale.set(0, 0, 0);
    this.pulseRing.scale.set(0, 0, 0);

    gsap.to(this.container.position, {
      y: 0,
      duration: 0.72,
      delay,
      ease: "back.out(1.55)",
      onComplete: () => {
        this.hitMesh.visible = true;
      },
    });
    gsap.to(this.pinMaterial, {
      opacity: 1,
      duration: 0.24,
      delay,
      ease: "power2.out",
    });
    gsap.to(this.label.material, {
      opacity: 1,
      duration: 0.5,
      delay: delay + 0.12,
      ease: "power2.out",
    });
    gsap.to(this.shadowDot.scale, {
      x: 1,
      y: 1,
      z: 1,
      duration: 0.42,
      delay: delay + 0.46,
      ease: "power2.out",
    });
    gsap.to(this.shadowMaterial, {
      opacity: SHADOW_OPACITY,
      duration: 0.34,
      delay: delay + 0.46,
      ease: "power2.out",
    });
    gsap.to(this.baseDot.scale, {
      x: 1,
      y: 1,
      z: 1,
      duration: 0.4,
      delay: delay + 0.5,
      ease: "power2.out",
    });
    gsap.to(this.baseMaterial, {
      opacity: BASE_OPACITY,
      duration: 0.32,
      delay: delay + 0.5,
      ease: "power2.out",
    });
    this._pulseStartCall = gsap.delayedCall(delay + 0.8, () => this._startPulse());
  }

  _startPulse() {
    if (this._pulseTween) this._pulseTween.kill();
    if (this._pulseOpacityTween) this._pulseOpacityTween.kill();
    if (this._pulseStartCall) this._pulseStartCall.kill();
    this._pulseStartCall = null;
    this.pulseRing.scale.set(0.55, 0.55, 0.55);
    this.pulseMaterial.opacity = PULSE_OPACITY;
    this._pulseTween = gsap.to(this.pulseRing.scale, {
      x: 1.85,
      y: 1.85,
      z: 1.85,
      duration: 1.9,
      ease: "sine.out",
      repeat: -1,
      repeatDelay: 0.35,
    });
    this._pulseOpacityTween = gsap.fromTo(
      this.pulseMaterial,
      { opacity: PULSE_OPACITY },
      {
        opacity: 0,
        duration: 1.9,
        ease: "sine.out",
        repeat: -1,
        repeatDelay: 0.35,
      }
    );
  }

  /** 针顶世界坐标（供取景与 hover 投影用）。 */
  get worldPosition() {
    return this.container.localToWorld(
      new THREE.Vector3(0, PIN_HEIGHT, 0)
    );
  }

  /** 基座世界坐标（取景注视点用）。 */
  get baseWorldPosition() {
    return this.container.localToWorld(new THREE.Vector3(0, 0, 0));
  }

  update() {
    // Sprite 自动 billboard，无需手动朝向。预留接口（距离淡出等）。
  }

  dispose() {
    this._killTweens();
    this.pin.geometry.dispose();
    this.pinMaterial.dispose();
    this.shadowDot.geometry.dispose();
    this.shadowMaterial.dispose();
    this.pulseRing.geometry.dispose();
    this.pulseMaterial.dispose();
    this.baseDot.geometry.dispose();
    this.baseMaterial.dispose();
    this.hitMesh.geometry.dispose();
    this.hitMesh.material.dispose();
    if (this.label.material.map) this.label.material.map.dispose();
    this.label.material.dispose();
  }
}
