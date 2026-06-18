// 地图粒子层 —— 用轻薄的半透明点精灵做地图氛围层。
// 桌面端可由外部传入鼠标投影点，附近粒子会被鼠标流场带动。
import * as THREE from "three";

const PARTICLE_VERTEX = `
attribute float aSize;
attribute float aAlpha;
attribute float aPhase;
attribute float aTint;
attribute float aTwinkle;
attribute float aInteraction;

uniform float uPointScale;
uniform float uPixelRatio;

varying float vAlpha;
varying float vPhase;
varying float vTint;
varying float vTwinkle;
varying float vInteraction;

void main() {
  vAlpha = aAlpha;
  vPhase = aPhase;
  vTint = aTint;
  vTwinkle = aTwinkle;
  vInteraction = aInteraction;

  vec4 mvPosition = modelViewMatrix * vec4(position, 1.0);
  float perspective = uPointScale / max(0.25, -mvPosition.z);
  gl_PointSize = max(
    2.15,
    aSize * perspective * uPixelRatio * (1.0 + aInteraction * 0.32)
  );
  gl_Position = projectionMatrix * mvPosition;
}
`;

const PARTICLE_FRAGMENT = `
precision highp float;

uniform vec3 uColor;
uniform vec3 uAccentColor;
uniform float uOpacity;
uniform float uTime;

varying float vAlpha;
varying float vPhase;
varying float vTint;
varying float vTwinkle;
varying float vInteraction;

float circle(float radius, float limit, float feather) {
  return 1.0 - smoothstep(limit, limit + feather, radius);
}

void main() {
  vec2 p = gl_PointCoord - 0.5;
  float d = length(p);
  float alphaShape = circle(d, 0.13, 0.3);
  alphaShape *= 0.58 + circle(d, 0.052, 0.12) * 0.28;

  float pulse = 0.78 + sin(uTime * vTwinkle + vPhase) * 0.22;
  float interaction = clamp(vInteraction, 0.0, 1.0);
  float alpha = clamp(alphaShape, 0.0, 0.86) * vAlpha * uOpacity * mix(pulse, 1.16, interaction);

  if (alpha < 0.006) discard;

  vec3 color = mix(uColor, uAccentColor, clamp(vTint * 0.16 + interaction * 0.1, 0.0, 0.24));
  gl_FragColor = vec4(color, alpha);
}
`;

const MAP_ROUTES = [
  [
    [-4.7, 1.05],
    [-3.15, 1.72],
    [-1.35, 1.18],
    [0.35, 2.06],
    [2.55, 1.44],
    [4.0, 1.72],
  ],
  [
    [-3.1, -2.78],
    [-1.25, -1.45],
    [0.82, -1.86],
    [2.35, -0.82],
    [4.38, -1.16],
  ],
  [
    [-4.4, -0.18],
    [-2.15, 0.1],
    [-0.3, -0.2],
    [1.24, 0.66],
    [3.4, 0.36],
  ],
  [
    [-1.45, 3.25],
    [-0.15, 2.2],
    [1.35, 1.62],
    [2.68, 0.55],
    [3.82, -0.62],
  ],
];

function lerp(a, b, t) {
  return a + (b - a) * t;
}

export default class Particles {
  /**
   * @param {Object} opts
   * @param {number} [opts.count]       粒子数（移动端降低）
   * @param {number} [opts.radius]      分布半径（覆盖地图）
   * @param {string} [opts.color]       基础粒子色（随主题）
   * @param {string} [opts.accentColor] 鼠标/重点粒子的强调色
   * @param {number} [opts.height]      悬浮层厚度
   */
  constructor(opts = {}) {
    this.count = opts.count != null ? opts.count : 600;
    this.radius = opts.radius != null ? opts.radius : 6.2;
    this.height = opts.height != null ? opts.height : 0.48;
    this.baseY = opts.baseY != null ? opts.baseY : 0.24;
    this.baseOpacity = 1.0;
    this.opacityProgress = 1;

    this._drag = new THREE.Vector2(0, 0);
    this._time = 0;
    this._pointerTarget = new THREE.Vector2();
    this._pointerCurrent = new THREE.Vector2();
    this._lastPointerTarget = new THREE.Vector2();
    this._pointerVelocity = new THREE.Vector2();
    this._pointerActive = false;
    this._pointerStrength = 0;

    this._build({
      color: opts.color || "#438f67",
      accentColor: opts.accentColor || opts.accent || "#217a4d",
    });
  }

  _build({ color, accentColor }) {
    const n = this.count;
    this.positions = new Float32Array(n * 3);
    this.velocities = new Float32Array(n * 3);
    this.home = new Float32Array(n * 3);
    this.phase = new Float32Array(n);
    this.speed = new Float32Array(n);
    this.sizes = new Float32Array(n);
    this.alphas = new Float32Array(n);
    this.tints = new Float32Array(n);
    this.twinkles = new Float32Array(n);
    this.interactions = new Float32Array(n);

    const routeCount = Math.floor(n * 0.34);

    for (let i = 0; i < n; i++) {
      const ix = i * 3;
      const isRouteParticle = i < routeCount;
      let x;
      let z;

      if (isRouteParticle) {
        const routeIndex = i % MAP_ROUTES.length;
        const routeSlot = Math.floor(i / MAP_ROUTES.length);
        const routeSlots = Math.max(1, Math.ceil(routeCount / MAP_ROUTES.length));
        const t = (routeSlot + Math.random() * 0.92) / routeSlots;
        const p = this._sampleRoute(MAP_ROUTES[routeIndex], t);
        x = p.x + (Math.random() - 0.5) * 0.18;
        z = p.z + (Math.random() - 0.5) * 0.16;
      } else {
        const p = this._sampleScatter();
        x = p.x;
        z = p.z;
      }

      const y =
        this.baseY +
        (Math.random() - 0.5) * this.height +
        (isRouteParticle ? Math.random() * 0.18 : 0);

      this.positions[ix] = x;
      this.positions[ix + 1] = y;
      this.positions[ix + 2] = z;
      this.home[ix] = x;
      this.home[ix + 1] = y;
      this.home[ix + 2] = z;

      this.velocities[ix] = (Math.random() - 0.5) * 0.05;
      this.velocities[ix + 1] = (Math.random() - 0.5) * 0.02;
      this.velocities[ix + 2] = (Math.random() - 0.5) * 0.05;
      this.phase[i] = Math.random() * Math.PI * 2;
      this.speed[i] = 1.2 + Math.random() * 1.9;
      this.sizes[i] = isRouteParticle
        ? 0.082 + Math.random() * 0.038
        : 0.064 + Math.random() * 0.034;
      this.alphas[i] = isRouteParticle
        ? 0.52 + Math.random() * 0.2
        : 0.38 + Math.random() * 0.18;
      this.tints[i] = isRouteParticle
        ? 0.1 + Math.random() * 0.18
        : Math.random() * 0.12;
      this.twinkles[i] = 1.2 + Math.random() * 1.8;
      this.interactions[i] = 0;
    }

    const geometry = new THREE.BufferGeometry();
    this._posAttr = new THREE.BufferAttribute(this.positions, 3);
    this._posAttr.setUsage(THREE.DynamicDrawUsage);
    geometry.setAttribute("position", this._posAttr);
    geometry.setAttribute("aSize", new THREE.BufferAttribute(this.sizes, 1));
    geometry.setAttribute("aAlpha", new THREE.BufferAttribute(this.alphas, 1));
    geometry.setAttribute("aPhase", new THREE.BufferAttribute(this.phase, 1));
    geometry.setAttribute("aTint", new THREE.BufferAttribute(this.tints, 1));
    geometry.setAttribute("aTwinkle", new THREE.BufferAttribute(this.twinkles, 1));
    this._interactionAttr = new THREE.BufferAttribute(this.interactions, 1);
    this._interactionAttr.setUsage(THREE.DynamicDrawUsage);
    geometry.setAttribute("aInteraction", this._interactionAttr);

    this.material = new THREE.ShaderMaterial({
      vertexShader: PARTICLE_VERTEX,
      fragmentShader: PARTICLE_FRAGMENT,
      transparent: true,
      depthWrite: false,
      depthTest: true,
      blending: THREE.NormalBlending,
      uniforms: {
        uColor: { value: new THREE.Color(color) },
        uAccentColor: { value: new THREE.Color(accentColor) },
        uOpacity: { value: this.baseOpacity },
        uTime: { value: 0 },
        uPixelRatio: { value: Math.min(window.devicePixelRatio || 1, 2) },
        uPointScale: { value: this._pointScale() },
      },
    });

    this.points = new THREE.Points(geometry, this.material);
    this.points.frustumCulled = false;
    this.points.renderOrder = 8;

    this.container = new THREE.Group();
    this.container.add(this.points);
  }

  _sampleRoute(route, t) {
    const clamped = Math.max(0, Math.min(0.999, t));
    const scaled = clamped * (route.length - 1);
    const index = Math.min(route.length - 2, Math.floor(scaled));
    const localT = scaled - index;
    const smoothT = localT * localT * (3 - 2 * localT);
    const [ax, az] = route[index];
    const [bx, bz] = route[index + 1];
    const dx = bx - ax;
    const dz = bz - az;
    const len = Math.sqrt(dx * dx + dz * dz) || 1;
    const bend = Math.sin(smoothT * Math.PI) * 0.16;

    return {
      x: lerp(ax, bx, smoothT) + (-dz / len) * bend,
      z: lerp(az, bz, smoothT) + (dx / len) * bend,
    };
  }

  _sampleScatter() {
    const angle = Math.random() * Math.PI * 2;
    const r = Math.sqrt(Math.random());
    const northPinch = 1 - Math.max(0, Math.sin(angle)) * 0.12;
    return {
      x: Math.cos(angle) * this.radius * 0.95 * r * northPinch,
      z: Math.sin(angle) * this.radius * 0.7 * r,
    };
  }

  _pointScale() {
    if (typeof window === "undefined") return 520;
    return Math.min(window.innerHeight || 720, 900) * 0.76;
  }

  applyDrag(dx, dz, strength = 1) {
    this._drag.x += dx * strength;
    this._drag.y += dz * strength;
  }

  setPointer(point, active = true) {
    if (!point) {
      this.clearPointer();
      return;
    }
    const nextTarget = new THREE.Vector2(point.x, point.z);
    if (this._pointerStrength <= 0.001) {
      this._pointerCurrent.copy(nextTarget);
      this._lastPointerTarget.copy(nextTarget);
      this._pointerVelocity.set(0, 0);
    } else {
      const delta = nextTarget.clone().sub(this._lastPointerTarget);
      this._pointerVelocity.add(delta.multiplyScalar(8.5));
      if (this._pointerVelocity.lengthSq() > 16) {
        this._pointerVelocity.setLength(4);
      }
      this._lastPointerTarget.copy(nextTarget);
    }
    this._pointerTarget.copy(nextTarget);
    this._pointerActive = active;
  }

  clearPointer() {
    this._pointerActive = false;
  }

  setColor(color) {
    this.material.uniforms.uColor.value.set(color);
  }

  setAccentColor(color) {
    this.material.uniforms.uAccentColor.value.set(color);
  }

  setOpacity(progress = 1) {
    const t = Math.max(0, Math.min(1, progress));
    this.opacityProgress = t;
    this.material.uniforms.uOpacity.value = this.baseOpacity * t;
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
    const interactions = this.interactions;
    const damp = Math.pow(0.955, dt * 60);
    const pull = 0.3 * dt;
    const dragX = this._drag.x;
    const dragZ = this._drag.y;
    const strengthTarget = this._pointerActive ? 1 : 0;
    const pointerEase = 1 - Math.exp(-dt * 12);
    const currentEase = 1 - Math.exp(-dt * 18);
    this._pointerStrength = lerp(this._pointerStrength, strengthTarget, pointerEase);
    this._pointerCurrent.lerp(this._pointerTarget, currentEase);

    const pointerRadius = 1.62;
    const pointerRadiusSq = pointerRadius * pointerRadius;
    const px = this._pointerCurrent.x;
    const pz = this._pointerCurrent.y;
    const wakeX = this._pointerVelocity.x;
    const wakeZ = this._pointerVelocity.y;
    const wakeSpeed = Math.min(1, this._pointerVelocity.length() / 1.7);
    const pointerStrength = this._pointerStrength;
    const minY = this.baseY - this.height * 0.85;
    const maxY = this.baseY + this.height * 1.95;

    for (let i = 0; i < n; i++) {
      const ix = i * 3;
      const iy = ix + 1;
      const iz = ix + 2;

      vel[ix] += dragX * dt * 1.8;
      vel[iz] += dragZ * dt * 1.8;

      const t = this._time * speed[i] + phase[i];
      const ambient = 0.09 * dt;
      vel[ix] += Math.cos(t * 1.32) * ambient;
      vel[iy] += Math.sin(t * 1.94) * ambient * 0.46;
      vel[iz] += Math.sin(t * 1.21) * ambient;

      let influence = 0;
      if (pointerStrength > 0.002) {
        const dx = pos[ix] - px;
        const dz = pos[iz] - pz;
        const distSq = dx * dx + dz * dz;
        if (distSq < pointerRadiusSq) {
          const dist = Math.sqrt(distSq) + 0.0001;
          const falloff = 1 - dist / pointerRadius;
          influence = falloff * falloff * pointerStrength;
          const radialForce = influence * 2.4 * dt;
          const wakeForce = influence * (0.2 + wakeSpeed * 0.92);
          const swirl = influence * wakeSpeed * 0.2;
          vel[ix] += (dx / dist) * radialForce + wakeX * wakeForce + (-dz / dist) * swirl;
          vel[iz] += (dz / dist) * radialForce + wakeZ * wakeForce + (dx / dist) * swirl;
          vel[iy] += influence * (0.12 + wakeSpeed * 0.16) * dt;
        }
      }

      interactions[i] = lerp(
        interactions[i],
        influence,
        1 - Math.exp(-dt * 14)
      );

      vel[ix] += (home[ix] - pos[ix]) * pull;
      vel[iy] += (home[iy] - pos[iy]) * pull * 0.72;
      vel[iz] += (home[iz] - pos[iz]) * pull;

      vel[ix] *= damp;
      vel[iy] *= damp;
      vel[iz] *= damp;

      pos[ix] += vel[ix] * dt;
      pos[iy] += vel[iy] * dt;
      pos[iz] += vel[iz] * dt;

      if (pos[iy] < minY) {
        pos[iy] = minY;
        vel[iy] *= -0.22;
      } else if (pos[iy] > maxY) {
        pos[iy] = maxY;
        vel[iy] *= -0.22;
      }
    }

    this._drag.multiplyScalar(Math.pow(0.84, dt * 60));
    this._pointerVelocity.multiplyScalar(Math.pow(0.68, dt * 60));

    this.material.uniforms.uTime.value = this._time;
    this._posAttr.needsUpdate = true;
    this._interactionAttr.needsUpdate = true;
  }

  /** 视口/像素比变化时刷新点精灵缩放。 */
  refreshViewportScale() {
    if (!this.material) return;
    this.material.uniforms.uPixelRatio.value = Math.min(
      window.devicePixelRatio || 1,
      2
    );
    this.material.uniforms.uPointScale.value = this._pointScale();
  }

  dispose() {
    this.points.geometry.dispose();
    this.material.dispose();
  }
}
