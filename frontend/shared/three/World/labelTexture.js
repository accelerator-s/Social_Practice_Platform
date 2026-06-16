// 用 Canvas 生成中文地点标签纹理。
// 支持主题色（亮/暗），针顶 Sprite 用。
import * as THREE from "three";

export function makeLabelCanvasTexture(text, opts = {}) {
  const ink = opts.ink || "#2b2b2b"; // 文字主色
  const font =
    opts.font ||
    "400 46px 'DunHuangFeiTianXingKai', 'Songti SC', 'SimSun', serif";

  const dpr = 2;
  const w = 256;
  const h = 96;
  const canvas = document.createElement("canvas");
  canvas.width = w * dpr;
  canvas.height = h * dpr;
  const ctx = canvas.getContext("2d");
  ctx.scale(dpr, dpr);

  ctx.clearRect(0, 0, w, h);
  ctx.font = font;
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";

  const cx = w / 2;
  const cy = h / 2;

  ctx.fillStyle = ink;
  ctx.fillText(text, cx, cy);

  const tex = new THREE.CanvasTexture(canvas);
  tex.minFilter = THREE.LinearFilter;
  tex.needsUpdate = true;
  return tex;
}
