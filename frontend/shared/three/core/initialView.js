// 首页地图初始取景：按视口宽高比给出注视点/相机偏移与缩放范围。
import * as THREE from "three";

export function initialMapView(width, height) {
  const aspect = width / Math.max(height, 1);

  if (width < 768) {
    return {
      target: new THREE.Vector3(0, 0, -0.12),
      offset: new THREE.Vector3(0, 14.8, 27.8),
      minDistance: 16.5,
      maxDistance: 32,
    };
  }

  if (aspect < 1.35) {
    return {
      target: new THREE.Vector3(0, 0, -0.42),
      offset: new THREE.Vector3(0, 5.8, 10.9),
      minDistance: 7.2,
      maxDistance: 17,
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
