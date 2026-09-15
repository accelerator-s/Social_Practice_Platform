// 世界坐标 → 屏幕像素投影，及针顶标签的屏幕包围盒估算（hover 小卡避让用）。
import * as THREE from "three";

export function worldToScreen(camera, canvas, worldPosition) {
  if (!canvas || !camera || !worldPosition) return null;
  const rect = canvas.getBoundingClientRect();
  const projected = worldPosition.clone().project(camera);
  return {
    x: rect.left + (projected.x * 0.5 + 0.5) * rect.width,
    y: rect.top + (-projected.y * 0.5 + 0.5) * rect.height,
    visible: projected.z > -1 && projected.z < 1,
  };
}

export function markerLabelScreenBox(camera, canvas, marker) {
  if (!marker || !marker.label || !canvas || !camera) return null;
  const center = new THREE.Vector3();
  marker.label.getWorldPosition(center);
  const screen = worldToScreen(camera, canvas, center);
  if (!screen || !screen.visible) return null;

  const rect = canvas.getBoundingClientRect();
  const distance = Math.max(0.001, camera.position.distanceTo(center));
  const fov = THREE.MathUtils.degToRad(camera.fov);
  const pixelsPerWorld = rect.height / (2 * Math.tan(fov / 2) * distance);
  const nameLength = Array.from(String(marker.labelText || "")).length || 2;
  const textRatio = THREE.MathUtils.clamp(
    (nameLength * 48 + 22) / 256,
    0.38,
    0.9
  );
  const width = THREE.MathUtils.clamp(
    marker.label.scale.x * textRatio * pixelsPerWorld,
    72,
    220
  );
  const height = THREE.MathUtils.clamp(
    marker.label.scale.y * 0.72 * pixelsPerWorld,
    42,
    82
  );

  return {
    x: screen.x,
    y: screen.y,
    width,
    height,
    left: screen.x - width / 2,
    top: screen.y - height / 2,
    right: screen.x + width / 2,
    bottom: screen.y + height / 2,
  };
}
