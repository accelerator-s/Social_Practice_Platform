// 经纬度 → 场景平面坐标投影。
// 采用 Albers 等积圆锥投影（中国地图标准投影），取代旧的「单一 mid-latitude cosLat
// 等距圆柱」——后者对横跨 3.4°N~53.6°N 的中国南北严重变形，轮廓不像中国。
// 标准纬线 φ1=25, φ2=47，中央经线 lon0=105，原点纬度 lat0=35。
// 返回的 project(lng,lat) -> [x, z]（XZ 平面，Y 为高度/法向）。

const DEG = Math.PI / 180;

// 构造 Albers 等积圆锥投影函数（输出未归一化的平面坐标 [xa, ya]）。
function makeAlbers({ phi1, phi2, lon0, lat0 }) {
  const p1 = phi1 * DEG;
  const p2 = phi2 * DEG;
  const l0 = lon0 * DEG;
  const a0 = lat0 * DEG;

  const n = (Math.sin(p1) + Math.sin(p2)) / 2;
  const C = Math.cos(p1) * Math.cos(p1) + 2 * n * Math.sin(p1);
  const rho = (phi) => Math.sqrt(C - 2 * n * Math.sin(phi)) / n;
  const rho0 = rho(a0);

  return (lng, lat) => {
    const lam = lng * DEG;
    const phi = lat * DEG;
    const r = rho(phi);
    const theta = n * (lam - l0);
    const xa = r * Math.sin(theta);
    const ya = rho0 - r * Math.cos(theta);
    return [xa, ya];
  };
}

export function createProjection(geo, { scale = 1, center } = {}) {
  const albers = makeAlbers({ phi1: 25, phi2: 47, lon0: 105, lat0: 35 });

  const eachCoord = (coords, cb) => {
    if (typeof coords[0] === "number") {
      cb(coords);
    } else {
      for (const c of coords) eachCoord(c, cb);
    }
  };

  // 原始经纬度 bbox（bounds 仍按经纬度报告，外部依赖不变）。
  let minLng = Infinity,
    maxLng = -Infinity,
    minLat = Infinity,
    maxLat = -Infinity;

  // 投影后的平面 bbox（用于归一化缩放/居中）。
  // 排除空 name 要素（南海诸岛碎点），避免它们撑大归一化范围。
  let minXa = Infinity,
    maxXa = -Infinity,
    minYa = Infinity,
    maxYa = -Infinity;

  for (const f of geo.features) {
    const skipForNorm = !f.properties || !f.properties.name;
    eachCoord(f.geometry.coordinates, ([lng, lat]) => {
      if (lng < minLng) minLng = lng;
      if (lng > maxLng) maxLng = lng;
      if (lat < minLat) minLat = lat;
      if (lat > maxLat) maxLat = lat;

      if (skipForNorm) return;
      const [xa, ya] = albers(lng, lat);
      if (xa < minXa) minXa = xa;
      if (xa > maxXa) maxXa = xa;
      if (ya < minYa) minYa = ya;
      if (ya > maxYa) maxYa = ya;
    });
  }

  const spanXa = maxXa - minXa;
  const spanYa = maxYa - minYa;
  const span = Math.max(spanXa, spanYa) || 1;
  const k = (scale || 1) / span;

  // 投影 bbox 中心，用于居中。
  const cxa = (minXa + maxXa) / 2;
  const cya = (minYa + maxYa) / 2;

  const ox = center ? center[0] : 0;
  const oz = center ? center[1] : 0;

  const project = (lng, lat) => {
    const [xa, ya] = albers(lng, lat);
    // ya 向北为正，场景 Z 轴向南为正屏幕下方，故取负。
    return [(xa - cxa) * k + ox, -(ya - cya) * k + oz];
  };

  return {
    project,
    bounds: { minLng, maxLng, minLat, maxLat },
    scale: k,
  };
}
