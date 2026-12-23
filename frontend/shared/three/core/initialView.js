// 首页地图初始取景：按视口宽高比给出注视点/相机偏移与缩放范围。
import * as THREE from "three";

// 竖屏相机更接近俯视，东西两端的透视放大较小。
export function mapOverviewDistance(camera, controls) {
  const halfWidth = camera.aspect < 1 ? 4.85 : 5.45;
  const halfFov = THREE.MathUtils.degToRad(camera.fov / 2);
  const fit = Math.max(7.65, halfWidth / (camera.aspect * Math.tan(halfFov)));
  return THREE.MathUtils.clamp(fit, controls.minDistance, controls.maxDistance);
}

// 窗口转向时保持全图取景，不打断用户已经放大的局部视图。
export function resizeMapView(camera, controls, width, height) {
  const offset = camera.position.clone().sub(controls.target);
  const wasOverview = Math.abs(offset.length() - mapOverviewDistance(camera, controls)) < 0.01;
  const view = initialMapView(width, height);
  controls.minDistance = view.minDistance;
  controls.maxDistance = view.maxDistance;
  camera.aspect = width / Math.max(height, 1);
  camera.updateProjectionMatrix();
  if (wasOverview && controls.enabled) {
    controls.target.copy(view.target);
    camera.position.copy(view.target).add(offset.setLength(mapOverviewDistance(camera, controls)));
    controls.update();
  }
}

export function initialMapView(width, height) {
  const aspect = Math.max(width, 1) / Math.max(height, 1);

  if (width < 768) {
    return {
      target: new THREE.Vector3(0, 0, -0.12),
      offset: new THREE.Vector3(0, 14.8, 27.8),
      minDistance: 16.5,
      maxDistance: Math.max(32, 21 / aspect),
    };
  }

  if (aspect < 1.35) {
    return {
      target: new THREE.Vector3(0, 0, -0.42),
      offset: new THREE.Vector3(0, 5.8, 10.9),
      minDistance: 7.2,
      maxDistance: Math.max(17, 21 / aspect),
    };
  }

  if (aspect > 1.65) {
    return {
      target: new THREE.Vector3(0, 0, -0.72),
      offset: new THREE.Vector3(0, 4.75, 8.8),
      minDistance: 6.4,
      maxDistance: 16,
    };
  }

  return {
    target: new THREE.Vector3(0, 0, -0.55),
    offset: new THREE.Vector3(0, 5.15, 9.65),
    minDistance: 6.7,
    maxDistance: 16,
  };
}
