// 浅色粒子层 —— 单个 THREE.Points（一个 BufferGeometry，单 draw call），悬浮于地图上方薄层。
// 物理极简低开销：每粒子基础缓慢漂移 + 阻尼；拖动地图时由外部注入 2D 冲量（applyDrag），
// 给粒子短暂速度，随后指数衰减回流。O(N)，无碰撞/无邻居查询；移动端降 N。
import * as THREE from "three";

export default class Particles {
  /**
   * @param {Object} opts
   * @param {number} [opts.count]   粒子数（移动端降低）
   * @param {number} [opts.radius]  分布半径（覆盖地图）
   * @param {string} [opts.color]   浅色（随主题）
   * @param {number} [opts.height]  悬浮层厚度
   */
  constructor(opts = {}) {
    this.count = opts.count != null ? opts.count : 600;
    this.radius = opts.radius != null ? opts.radius : 7;
    this.height = opts.height != null ? opts.height : 1.2;
    this.baseY = opts.baseY != null ? opts.baseY : 0.8;

    this._drag = new THREE.Vector2(0, 0); // 当前拖动冲量（XZ）
    this._time = 0;
    this._build(opts.color || "#cdbfa6");
  }

  _build(color) {
    const n = this.count;
    this.baseOpacity = 0.72;
    this.positions = new Float32Array(n * 3);
    this.velocities = new Float32Array(n * 3);
    this.home = new Float32Array(n * 3); // 回流目标（初始位）
    this.phase = new Float32Array(n);
    this.speed = new Float32Array(n);

    for (let i = 0; i < n; i++) {
      // 圆盘内随机分布。
      const ang = Math.random() * Math.PI * 2;
      const r = Math.sqrt(Math.random()) * this.radius;
      const x = Math.cos(ang) * r;
      const z = Math.sin(ang) * r;
      const y = this.baseY + (Math.random() - 0.5) * this.height;
      this.positions[i * 3] = x;
      this.positions[i * 3 + 1] = y;
      this.positions[i * 3 + 2] = z;
      this.home[i * 3] = x;
      this.home[i * 3 + 1] = y;
      this.home[i * 3 + 2] = z;
      // 更快的初始漂移，让视野静止时粒子仍有明显流动。
      this.velocities[i * 3] = (Math.random() - 0.5) * 0.16;
      this.velocities[i * 3 + 1] = (Math.random() - 0.5) * 0.045;
      this.velocities[i * 3 + 2] = (Math.random() - 0.5) * 0.16;
      this.phase[i] = Math.random() * Math.PI * 2;
      this.speed[i] = 2.2 + Math.random() * 2.6;
    }

    const geo = new THREE.BufferGeometry();
    this._posAttr = new THREE.BufferAttribute(this.positions, 3);
    this._posAttr.setUsage(THREE.DynamicDrawUsage);
    geo.setAttribute("position", this._posAttr);

    this.particleTexture = this._createParticleTexture();
    this.material = new THREE.PointsMaterial({
      color: new THREE.Color(color),
      size: 0.105,
      map: this.particleTexture,
      blending: THREE.AdditiveBlending,
      sizeAttenuation: true,
      transparent: true,
      opacity: this.baseOpacity,
      depthWrite: false,
      depthTest: true,
    });

    this.points = new THREE.Points(geo, this.material);
    this.points.frustumCulled = false;
    this.points.renderOrder = 8;
    this.container = this.points;
  }

  _createParticleTexture() {
    const size = 96;
    const canvas = document.createElement("canvas");
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d");

    // 柔软的绒毛点：只做透明度羽化，不做偏心高光或暗边。
    const gradient = ctx.createRadialGradient(
      size * 0.5,
      size * 0.5,
      0,
      size * 0.5,
      size * 0.5,
      size * 0.48
    );
    gradient.addColorStop(0, "rgba(255,255,255,0.92)");
    gradient.addColorStop(0.46, "rgba(255,255,255,0.72)");
    gradient.addColorStop(0.78, "rgba(255,255,255,0.2)");
    gradient.addColorStop(1, "rgba(255,255,255,0)");
    ctx.fillStyle = gradient;
    ctx.fillRect(0, 0, size, size);

    ctx.globalCompositeOperation = "lighter";
    for (let i = 0; i < 46; i++) {
      const angle = Math.random() * Math.PI * 2;
      const radius = size * (0.24 + Math.random() * 0.26);
      const x = size * 0.5 + Math.cos(angle) * radius;
      const y = size * 0.5 + Math.sin(angle) * radius;
      const dotRadius = size * (0.012 + Math.random() * 0.026);
      ctx.beginPath();
      ctx.arc(x, y, dotRadius, 0, Math.PI * 2);
      ctx.fillStyle = `rgba(255,255,255,${0.1 + Math.random() * 0.18})`;
      ctx.fill();
    }

    const texture = new THREE.CanvasTexture(canvas);
    texture.needsUpdate = true;
    return texture;
  }

  applyDrag(dx, dz, strength = 1) {
    this._drag.x += dx * strength;
    this._drag.y += dz * strength;
  }

  setColor(color) {
    this.material.color.set(color);
  }

  setOpacity(progress = 1) {
    this.material.opacity = this.baseOpacity * Math.max(0, Math.min(1, progress));
  }

  /** 每帧积分。dt 秒。 */
  update(dt) {
    this._time += dt;
    const n = this.count;
    const pos = this.positions;
    const vel = this.velocities;
    const home = this.home;
    const phase = this.phase;
    const speed = this.speed;
    const damp = Math.pow(0.975, dt * 60); // 速度阻尼
    const pull = 0.32 * dt; // 回流弹簧
    const dragX = this._drag.x;
    const dragZ = this._drag.y;

    for (let i = 0; i < n; i++) {
      const ix = i * 3;
      const iy = ix + 1;
      const iz = ix + 2;

      // 拖动冲量（按距中心略微差异化，制造层次）。
      vel[ix] += dragX * dt * 2.0;
      vel[iz] += dragZ * dt * 2.0;

      // 不拖动时也持续轻微随机漂浮，保持空气感。
      const t = this._time * speed[i] + phase[i];
      const ambient = 0.42 * dt;
      vel[ix] += Math.cos(t * 1.72) * ambient;
      vel[iy] += Math.sin(t * 2.28) * ambient * 0.62;
      vel[iz] += Math.sin(t * 1.58) * ambient;

      // 回流弹簧（拉回 home）。
      vel[ix] += (home[ix] - pos[ix]) * pull;
      vel[iy] += (home[iy] - pos[iy]) * pull * 0.5;
      vel[iz] += (home[iz] - pos[iz]) * pull;

      // 阻尼。
      vel[ix] *= damp;
      vel[iy] *= damp;
      vel[iz] *= damp;

      // 积分。
      pos[ix] += vel[ix] * dt;
      pos[iy] += vel[iy] * dt;
      pos[iz] += vel[iz] * dt;
    }

    // 拖动冲量指数衰减回 0。
    this._drag.multiplyScalar(Math.pow(0.85, dt * 60));
    this._posAttr.needsUpdate = true;
  }

  dispose() {
    this.points.geometry.dispose();
    if (this.particleTexture) this.particleTexture.dispose();
    this.material.dispose();
  }
}
