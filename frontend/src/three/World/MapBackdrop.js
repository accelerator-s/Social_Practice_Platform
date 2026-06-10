import * as THREE from "three";

export default class MapBackdrop {
  constructor(theme = {}) {
    this.theme = theme;
    this.container = new THREE.Group();
    this.container.position.y = -0.018;
    this._build();
  }

  _build() {
    const particleColor = this.theme.particle || "#cdbfa6";
    const accentColor = this.theme.accent || "#007b23";
    this.paperOpacity = 0.16;
    this.mapMarkOpacity = 0.12;

    this.paperMaterial = new THREE.PointsMaterial({
      color: new THREE.Color(particleColor),
      size: 0.018,
      sizeAttenuation: true,
      transparent: true,
      opacity: this.paperOpacity,
      depthWrite: false,
      depthTest: true,
    });
    this.mapMarkMaterial = new THREE.PointsMaterial({
      color: new THREE.Color(accentColor),
      size: 0.028,
      sizeAttenuation: true,
      transparent: true,
      opacity: this.mapMarkOpacity,
      depthWrite: false,
      depthTest: true,
    });

    this.paperPoints = new THREE.Points(this._createPaperGeometry(), this.paperMaterial);
    this.paperPoints.frustumCulled = false;
    this.paperPoints.renderOrder = 0;
    this.container.add(this.paperPoints);

    this.mapMarks = new THREE.Points(this._createMapMarkGeometry(), this.mapMarkMaterial);
    this.mapMarks.frustumCulled = false;
    this.mapMarks.renderOrder = 0;
    this.container.add(this.mapMarks);
  }

  _createPaperGeometry() {
    const count = 360;
    const positions = new Float32Array(count * 3);
    for (let i = 0; i < count; i++) {
      const ix = i * 3;
      positions[ix] = (Math.random() - 0.5) * 14;
      positions[ix + 1] = -0.006;
      positions[ix + 2] = (Math.random() - 0.5) * 14;
    }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute("position", new THREE.BufferAttribute(positions, 3));
    return geo;
  }

  _createMapMarkGeometry() {
    const marks = [];
    this._pushDottedArc(marks, -3.6, -2.4, 1.1, 0.15, 1.75, 24);
    this._pushDottedArc(marks, 3.8, -2.1, 1.35, 2.55, 4.65, 28);
    this._pushDottedArc(marks, -4.2, 2.5, 0.95, 5.2, 7.1, 22);
    this._pushDottedArc(marks, 3.1, 2.7, 1.15, 3.2, 5.35, 24);
    this._pushDottedRoute(marks, [
      [-4.7, 1.1],
      [-3.2, 1.8],
      [-1.4, 1.2],
      [0.3, 2.1],
      [2.4, 1.5],
    ]);
    this._pushDottedRoute(marks, [
      [-2.7, -2.7],
      [-1.1, -1.5],
      [0.9, -1.9],
      [2.6, -0.9],
      [4.1, -1.2],
    ]);

    const positions = new Float32Array(marks.length * 3);
    for (let i = 0; i < marks.length; i++) {
      const ix = i * 3;
      positions[ix] = marks[i][0];
      positions[ix + 1] = -0.002;
      positions[ix + 2] = marks[i][1];
    }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute("position", new THREE.BufferAttribute(positions, 3));
    return geo;
  }

  _pushDottedArc(points, cx, cz, radius, start, end, count) {
    for (let i = 0; i < count; i++) {
      const t = start + ((end - start) * i) / Math.max(count - 1, 1);
      points.push([cx + Math.cos(t) * radius, cz + Math.sin(t) * radius]);
    }
  }

  _pushDottedRoute(points, route) {
    for (let i = 0; i < route.length - 1; i++) {
      const [ax, az] = route[i];
      const [bx, bz] = route[i + 1];
      for (let j = 0; j < 10; j++) {
        const t = j / 10;
        const bend = Math.sin(t * Math.PI) * 0.18;
        points.push([
          ax + (bx - ax) * t,
          az + (bz - az) * t + bend,
        ]);
      }
    }
  }

  setTheme(colors = {}) {
    this.theme = { ...this.theme, ...colors };
    if (colors.particle) this.paperMaterial.color.set(colors.particle);
    if (colors.accent) this.mapMarkMaterial.color.set(colors.accent);
  }

  setOpacity(progress = 1) {
    const t = Math.max(0, Math.min(1, progress));
    this.paperMaterial.opacity = this.paperOpacity * t;
    this.mapMarkMaterial.opacity = this.mapMarkOpacity * t;
  }

  dispose() {
    this.paperPoints.geometry.dispose();
    this.paperMaterial.dispose();
    this.mapMarks.geometry.dispose();
    this.mapMarkMaterial.dispose();
  }
}
