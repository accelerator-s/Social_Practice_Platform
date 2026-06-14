// 材质工厂 —— 地图填充、标签与基础拾取材质。
// uniform 名称与 GLSL 着色器保持一致。
import * as THREE from "three";

import revealVert from "./shaders/reveal.vert";
import fillFrag from "./shaders/fill.frag";
import labelFrag from "./shaders/label.frag";
import flatVert from "./shaders/flat.vert";
import flatFrag from "./shaders/flat.frag";

/**
 * 地图面填充材质（mask × perlin 揭示）。
 * GeoJSON 方案下 mask 传入纯白 1x1 纹理，由几何本身定义轮廓。
 */
export function createFillMaterial(opts = {}) {
  return new THREE.ShaderMaterial({
    transparent: true,
    // depthTest:true —— 所有省面共面于 y≈0，开启深度测试消除相机倾斜时
    // 的画家序歧义（旧版 false 导致省份互相穿插/糊成一团）。
    // 仍保留 depthWrite:false（半透明面不写深度），避免吃掉上层针/标签。
    depthTest: true,
    depthWrite: false,
    lights: false,
    vertexShader: revealVert,
    fragmentShader: fillFrag,
    side: THREE.DoubleSide,
    uniforms: {
      uMask: { value: opts.mask },
      uColor: { value: opts.color },
      uRevealTexture: { value: opts.revealTexture },
      uRevealTextureFrequency: { value: opts.textureFrequency },
      uRevealRandomFrequency: { value: opts.randomFrequency },
      uRevealProgress: { value: 0 },
      uAlpha: { value: opts.alpha != null ? opts.alpha : 1 },
    },
  });
}

/** 标签材质（perlin 揭示 + 视差）。原 se()。 */
export function createLabelMaterial(opts = {}) {
  return new THREE.ShaderMaterial({
    transparent: true,
    depthTest: false,
    depthWrite: false,
    lights: false,
    vertexShader: revealVert,
    fragmentShader: labelFrag,
    uniforms: {
      uTime: { value: 0 },
      uLabel: { value: opts.label },
      uMask: { value: opts.mask },
      uMaskStep: { value: opts.maskStep != null ? opts.maskStep : 0.5 },
      uPencilColor: { value: opts.pencilColor },
      uPaperColor: { value: opts.paperColor },
      uPlaceholderColor: { value: opts.placeholderColor },
      uParallax: { value: new THREE.Vector2() },
      uRevealTexture: { value: opts.revealTexture },
      uRevealTextureFrequency: { value: opts.textureFrequency },
      uRevealRandomFrequency: { value: opts.randomFrequency },
      uRevealProgress: { value: 1 },
      uLabelProgress: { value: 0 },
      uPlaceholderProgress: { value: 0 },
    },
  });
}

/** 纯色拾取/交互材质。原 te()。 */
export function createFlatMaterial(opts = {}) {
  return new THREE.ShaderMaterial({
    transparent: false,
    depthTest: false,
    depthWrite: false,
    lights: false,
    vertexColors: true,
    vertexShader: flatVert,
    fragmentShader: flatFrag,
    uniforms: {
      uColor: { value: opts.color },
      uAlpha: { value: opts.alpha },
    },
  });
}

/**
 * 省界/国界线材质。普通 LineBasicMaterial，随主题着色。
 * 边界抬升于面之上（y=borderLift）+ depthTest 保证倾斜下不被面覆盖。
 */
export function createBorderMaterial(opts = {}) {
  return new THREE.LineBasicMaterial({
    color: new THREE.Color(opts.color || "#2b2b2b"),
    transparent: true,
    opacity: opts.opacity != null ? opts.opacity : 0.55,
    depthTest: true,
    depthWrite: false,
  });
}

/**
 * 城市标记针材质（竖线 + 基座）。场景无灯光，用 MeshBasicMaterial。
 */
export function createMarkerMaterial(opts = {}) {
  return new THREE.MeshBasicMaterial({
    color: new THREE.Color(opts.color || "#007b23"),
    transparent: true,
    opacity: opts.opacity != null ? opts.opacity : 1,
    depthTest: true,
    depthWrite: false,
  });
}

/** 1x1 纯白纹理：GeoJSON 几何方案下作为 uMask，使遮罩处处为 1。 */
export function createWhiteTexture() {
  const data = new Uint8Array([255, 255, 255, 255]);
  const tex = new THREE.DataTexture(data, 1, 1, THREE.RGBAFormat);
  tex.needsUpdate = true;
  return tex;
}
