// 用 Canvas 生成中文地点标签纹理。
// 支持主题色（亮/暗），针顶 Sprite 用。
import * as THREE from "three";

export function makeLabelCanvasTexture(text, opts = {}) {
  const ink = opts.ink || "#2b2b2b"; // 文字主色
  const font =
    opts.font ||
    "400 46px 'DunHuangFeiTianXingKai', 'Songti SC', 'SimSun', serif";

  const dpr = 2;
  const h = 96;
  const canvas = document.createElement("canvas");
  const ctx = canvas.getContext("2d");
  ctx.font = font;
  ctx.textAlign = "center";
  // 行楷笔画可能越过字宽。按中心到两端较远的一侧留出描边空间。
  const metrics = ctx.measureText(text);
  const half = Math.max(metrics.width / 2, metrics.actualBoundingBoxLeft, metrics.actualBoundingBoxRight);
  const w = 2 * (Math.ceil(half) + 12);
  canvas.width = w * dpr;
  canvas.height = h * dpr;
  ctx.scale(dpr, dpr);

  ctx.font = font;
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";

  const cx = w / 2;
  const cy = h / 2;

  ctx.lineJoin = "round";
  ctx.lineWidth = 4;
  ctx.strokeStyle = opts.paper || "#fff";
  ctx.strokeText(text, cx, cy);
  ctx.fillStyle = ink;
  ctx.fillText(text, cx, cy);

  const tex = new THREE.CanvasTexture(canvas);
  tex.minFilter = THREE.LinearFilter;
  tex.needsUpdate = true;
  return tex;
}
