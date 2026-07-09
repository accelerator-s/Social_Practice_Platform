// Experience 单例 —— 统管 Renderer/Camera/Scene/Time/Sizes/Resources/World。
// 沿用原「场景常驻、页面叠加」结构：mount(canvas) 一次，路由切换只调 setVisible/setFaded。
import * as THREE from "three";
import gsap from "gsap";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";

import Time from "./core/Time.js";
import Sizes from "./core/Sizes.js";
import Resources from "./core/Resources.js";
import ChinaMap from "./World/ChinaMap.js";

import { fetchPublicMapActivities, fetchPublicMapLocations } from "../data/api.js";

let instance = null;

class Experience {
  constructor() {
    this.canvas = null;
    this.mounted = false;
    this.map = null;
    this._faded = false;
    this._visible = true;
    this._onSelect = null;
    this._onHover = null;
    this._hoverPayload = null;
    this._lastHoverScreen = null;
    this._mapFillRequested = false;
    this._mapContentRequested = false;
    this._pendingRevealOptions = null;
    this._mapContentPromise = null;
    this._mapDataState = { loading: true, empty: false, error: null };
    this._onMapDataState = null;
  }

  /** 设置点击省份后的回调（由 App 注入 router.push）。 */
  setSelectHandler(fn) {
    this._onSelect = fn;
    if (this.map) this.map.onSelect = fn;
  }

  /** 设置城市针 hover 后的预览回调（由 App 渲染 HTML 浮层）。 */
  setHoverHandler(fn) {
    this._onHover = typeof fn === "function" ? fn : null;
    if (this.map) this.map.onHover = (payload) => this._handleMapHover(payload);
  }

  setMapDataStateHandler(fn) {
    this._onMapDataState = typeof fn === "function" ? fn : null;
    this._emitMapDataState();
  }

  _setMapDataState(next) {
    this._mapDataState = { ...this._mapDataState, ...next };
    this._emitMapDataState();
  }

  _emitMapDataState() {
    if (this._onMapDataState) {
      this._onMapDataState({ ...this._mapDataState });
    }
  }

  _initialMapView() {
    const width = this.sizes ? this.sizes.width : window.innerWidth;
    const height = this.sizes ? this.sizes.height : window.innerHeight;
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

  async _ensureMapLabelFont() {
    if (
      typeof document === "undefined" ||
      !document.fonts ||
      !document.fonts.load
    ) {
      return;
    }
    try {
      await Promise.race([
        document.fonts.load("400 46px 'DunHuangFeiTianXingKai'"),
        new Promise((resolve) => setTimeout(resolve, 900)),
      ]);
    } catch (e) {
      /* font fallback is acceptable */
    }
  }

  async mount(canvas) {
    if (this.mounted) {
      // 已挂载：把画布换到当前（路由复用）。
      return;
    }
    this.canvas = canvas;
    this.mounted = true;

    this.sizes = new Sizes();
    this.time = new Time();
    this.scene = new THREE.Scene();

    this.camera = new THREE.PerspectiveCamera(
      40,
      this.sizes.width / this.sizes.height,
      0.1,
      100
    );
    const initialView = this._initialMapView();
    this.camera.position.copy(initialView.target).add(initialView.offset);
    this.camera.lookAt(initialView.target);

    this.renderer = new THREE.WebGLRenderer({
      canvas,
      antialias: true,
      alpha: true,
    });
    this.renderer.setSize(this.sizes.width, this.sizes.height);
    this.renderer.setPixelRatio(this.sizes.pixelRatio);
    this.renderer.setClearColor(0x000000, 0);

    // 轨道控制器：旋转 + 缩放 + 平移，带阻尼。
    this.controls = new OrbitControls(this.camera, this.canvas);
    this.controls.enableDamping = true;
    this.controls.dampingFactor = 0.08;
    this.controls.enablePan = true;
    this.controls.panSpeed = 1.05;
    this.controls.screenSpacePanning = true;
    this.controls.target.copy(initialView.target);
    this._minMapDistance = initialView.minDistance;
    this.controls.minDistance = this._minMapDistance;
    this.controls.maxDistance = initialView.maxDistance;
    this._angledPolarAngle = this.controls.getPolarAngle();
    this._overviewPolarAngle = 0.001;
    const initialDistance = this.camera.position.distanceTo(this.controls.target);
    const initialTiltProgress = THREE.MathUtils.clamp(
      (initialDistance - this.controls.minDistance) /
        (this.controls.maxDistance - this.controls.minDistance),
      0,
      1
    );
    const initialPolarAngle = THREE.MathUtils.lerp(
      this._angledPolarAngle,
      this._overviewPolarAngle,
      initialTiltProgress
    );
    const initialSpherical = new THREE.Spherical(
      initialDistance,
      initialPolarAngle,
      this.controls.getAzimuthalAngle()
    );
    this.camera.position.copy(
      new THREE.Vector3().setFromSpherical(initialSpherical).add(this.controls.target)
    );
    this._currentPolarAngle = initialPolarAngle;
    this._targetPolarAngle = initialPolarAngle;
    this._lastTiltSync = 0;
    this.controls.minPolarAngle = initialPolarAngle;
    this.controls.maxPolarAngle = initialPolarAngle;
    this.controls.mouseButtons = {
      LEFT: THREE.MOUSE.PAN,
      MIDDLE: THREE.MOUSE.DOLLY,
      RIGHT: null,
    };
    this._preventContextMenu = (event) => event.preventDefault();
    this.canvas.addEventListener("contextmenu", this._preventContextMenu);
    this._wireControlsDrag();
    this._wireCameraYawDrag();
    this._wireParticlePointer();

    this.resources = new Resources();

    this.sizes.on("resize", () => this._resize());
    this.time.on("tick", () => this._tick());

    this._setMapDataState({ loading: true, empty: false, error: null });
    const resourcesReady = new Promise((res) => this.resources.on("ready", res));
    const locationsReady = fetchPublicMapLocations();
    await resourcesReady;

    let locations = [];
    let activities = [];
    try {
      locations = await locationsReady;
      activities = await fetchPublicMapActivities();
      this._setMapDataState({
        loading: false,
        empty: locations.length === 0,
        error: null,
      });
    } catch (error) {
      console.warn("[Experience] 首页地图公开数据加载失败。", error);
      this._setMapDataState({
        loading: false,
        empty: false,
        error,
      });
    }
    this.locations = locations;
    this.activities = activities;

    if (!this.resources.items.geo) {
      console.warn("[Experience] GeoJSON 未加载，地图无法渲染。");
      return;
    }

    await this._ensureMapLabelFont();

    this.map = new ChinaMap({
      geo: this.resources.items.geo,
      locations,
      activities,
      resources: this.resources.items,
      camera: this.camera,
      domElement: this.canvas,
      onSelect: this._onSelect || (() => {}),
      onHover: (payload) => this._handleMapHover(payload),
      theme: this._theme || {},
      particleCount: this.sizes.width < 768 ? 220 : 460,
    });
    this.scene.add(this.map.container);
    // 应用挂载前已设置的主题（App 可能在 ready 前调 setTheme）。
    if (this._theme) this.map.setTheme(this._theme);
    if (this._mapContentRequested) {
      this.revealMapContent(this._pendingRevealOptions || {});
    } else if (this._mapFillRequested) {
      this.revealMapFill();
    }
    // 转交揭示完成回调（封面标题退场）。
    if (this._onRevealDone) this.map.onRevealDone(this._onRevealDone);
  }

  /** 注册地图揭示完成回调（封面标题退场对齐）。 */
  onMapReady(fn) {
    this._onRevealDone = fn;
    if (this.map) this.map.onRevealDone(fn);
  }

  _handleMapHover(payload) {
    if (!payload || !payload.marker || !payload.activity) {
      this._clearHoverPreview();
      return;
    }
    this._hoverPayload = payload;
    this._lastHoverScreen = null;
    this._emitHoverPreview(true);
  }

  _worldToScreen(worldPosition) {
    if (!this.canvas || !this.camera || !worldPosition) return null;
    const rect = this.canvas.getBoundingClientRect();
    const projected = worldPosition.clone().project(this.camera);
    return {
      x: rect.left + (projected.x * 0.5 + 0.5) * rect.width,
      y: rect.top + (-projected.y * 0.5 + 0.5) * rect.height,
      visible: projected.z > -1 && projected.z < 1,
    };
  }

  _markerLabelScreenBox(marker) {
    if (!marker || !marker.label || !this.canvas || !this.camera) return null;
    const center = new THREE.Vector3();
    marker.label.getWorldPosition(center);
    const screen = this._worldToScreen(center);
    if (!screen || !screen.visible) return null;

    const rect = this.canvas.getBoundingClientRect();
    const distance = Math.max(0.001, this.camera.position.distanceTo(center));
    const fov = THREE.MathUtils.degToRad(this.camera.fov);
    const pixelsPerWorld =
      rect.height / (2 * Math.tan(fov / 2) * distance);
    const nameLength = Array.from(
      String((marker.location && marker.location.name) || "")
    ).length || 2;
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

  _emitHoverPreview(force = false) {
    if (!this._onHover || !this._hoverPayload) return;
    const marker = this._hoverPayload.marker;
    const screen = this._worldToScreen(marker.worldPosition);
    if (!screen || !screen.visible) {
      this._onHover(null);
      return;
    }
    if (!force && this._lastHoverScreen) {
      const dx = Math.abs(screen.x - this._lastHoverScreen.x);
      const dy = Math.abs(screen.y - this._lastHoverScreen.y);
      if (dx < 0.5 && dy < 0.5) return;
    }
    this._lastHoverScreen = screen;
    const { marker: _marker, ...payload } = this._hoverPayload;
    this._onHover({
      ...payload,
      screen,
      focusLabelBox: this._markerLabelScreenBox(marker),
    });
  }

  _clearHoverPreview() {
    this._hoverPayload = null;
    this._lastHoverScreen = null;
    if (this._onHover) this._onHover(null);
  }

  // 监听控制器拖动：以相机方位角/极角帧间差换算成 2D 冲量传给粒子。
  _wireControlsDrag() {
    this._prevAzimuth = this.controls.getAzimuthalAngle();
    this._prevPolar = this.controls.getPolarAngle();
    this._prevTarget = this.controls.target.clone();
    this.controls.addEventListener("change", () => {
      if (!this.map) return;
      const az = this.controls.getAzimuthalAngle();
      const po = this.controls.getPolarAngle();
      const dAz = az - this._prevAzimuth;
      const dPo = 0;
      const dTx = this.controls.target.x - this._prevTarget.x;
      const dTz = this.controls.target.z - this._prevTarget.z;
      this._prevAzimuth = az;
      this._prevPolar = po;
      this._prevTarget.copy(this.controls.target);
      this._lockPanHeight();
      this._clampCameraBounds();
      // 方位角/平移差 → XZ 冲量。
      this.map.applyDrag(dAz * 6 + dTx * 1.4, dPo * 6 + dTz * 1.4, 1);
    });
  }

  _wireCameraYawDrag() {
    this._rightDragging = false;
    this._lastRightX = 0;
    this._onPointerDownYaw = (event) => {
      if (event.button !== 2 || !this.controls) return;
      event.preventDefault();
      this._rightDragging = true;
      this._lastRightX = event.clientX;
      this.controls.enabled = false;
    };
    this._onPointerMoveYaw = (event) => {
      if (!this._rightDragging || !this.controls) return;
      const dx = event.clientX - this._lastRightX;
      this._lastRightX = event.clientX;
      this._yawCameraView(dx * 0.0016);
    };
    this._onPointerUpYaw = (event) => {
      if (event.button !== 2 || !this.controls) return;
      this._rightDragging = false;
      this._currentPolarAngle = this.controls.getPolarAngle();
      this._targetPolarAngle = this._currentPolarAngle;
      this.controls.minPolarAngle = this._currentPolarAngle;
      this.controls.maxPolarAngle = this._currentPolarAngle;
      this.controls.enabled = true;
      this.controls.update();
    };
    this.canvas.addEventListener("pointerdown", this._onPointerDownYaw);
    window.addEventListener("pointermove", this._onPointerMoveYaw);
    window.addEventListener("pointerup", this._onPointerUpYaw);
  }

  _wireParticlePointer() {
    const supportsFinePointer =
      typeof window !== "undefined" &&
      window.matchMedia &&
      window.matchMedia("(hover: hover) and (pointer: fine)").matches;
    if (!supportsFinePointer || !this.canvas) return;

    this._particlePointerNdc = new THREE.Vector2();
    this._particlePointerRaycaster = new THREE.Raycaster();
    this._particlePointerPlane = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
    this._particlePointerHit = new THREE.Vector3();

    this._onParticlePointerMove = (event) => {
      if (!this.map || !this.camera || !this.canvas) return;
      if (event.pointerType && !["mouse", "pen"].includes(event.pointerType)) {
        this.map.clearPointer();
        return;
      }
      const rect = this.canvas.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      this._particlePointerNdc.set(
        ((event.clientX - rect.left) / rect.width) * 2 - 1,
        -((event.clientY - rect.top) / rect.height) * 2 + 1
      );
      this._particlePointerRaycaster.setFromCamera(
        this._particlePointerNdc,
        this.camera
      );
      const hit = this._particlePointerRaycaster.ray.intersectPlane(
        this._particlePointerPlane,
        this._particlePointerHit
      );
      if (hit) this.map.setPointerWorld(this._particlePointerHit);
    };

    this._onParticlePointerLeave = () => {
      if (this.map) this.map.clearPointer();
    };

    this.canvas.addEventListener("pointermove", this._onParticlePointerMove);
    this.canvas.addEventListener("pointerleave", this._onParticlePointerLeave);
  }

  _yawCameraView(delta) {
    const direction = this.controls.target.clone().sub(this.camera.position);
    const flat = new THREE.Vector3(direction.x, 0, direction.z);
    if (flat.lengthSq() < 0.0001) return;
    flat.applyAxisAngle(new THREE.Vector3(0, 1, 0), -delta);
    this.controls.target.set(
      this.camera.position.x + flat.x,
      0,
      this.camera.position.z + flat.z
    );
    this.controls.update();
    this._clampCameraBounds();
  }

  _clampCameraBounds() {
    if (!this.controls || !this.camera) return;
    const limit = 4.8;
    const target = this.controls.target;
    const offset = this.camera.position.clone().sub(target);
    target.x = THREE.MathUtils.clamp(target.x, -limit, limit);
    target.z = THREE.MathUtils.clamp(target.z, -limit, limit);
    target.y = 0;
    this.camera.position.copy(target).add(offset);
  }

  _lockPanHeight() {
    if (!this.controls) return;
    const targetY = this.controls.target.y;
    if (Math.abs(targetY) < 0.0001) return;
    this.controls.target.y = 0;
    this.camera.position.y -= targetY;
  }

  _syncTiltWithDistance() {
    if (!this.controls) return;
    const target = this.controls.target;
    this._lockPanHeight();
    const offset = this.camera.position.clone().sub(target);
    const distance = THREE.MathUtils.clamp(
      offset.length(),
      this.controls.minDistance,
      this.controls.maxDistance
    );
    const progress = THREE.MathUtils.clamp(
      (distance - this.controls.minDistance) /
        (this.controls.maxDistance - this.controls.minDistance),
      0,
      1
    );
    this._targetPolarAngle = THREE.MathUtils.lerp(
      this._angledPolarAngle,
      this._overviewPolarAngle,
      progress
    );
    const elapsed = this.time ? this.time.elapsed : 0;
    const dt = Math.min(
      Math.max(((elapsed - this._lastTiltSync) || 16) * 0.001, 0.001),
      0.05
    );
    this._lastTiltSync = elapsed;
    const damping = 1 - Math.exp(-dt * 7.5);
    this._currentPolarAngle = THREE.MathUtils.lerp(
      this._currentPolarAngle,
      this._targetPolarAngle,
      damping
    );
    const spherical = new THREE.Spherical(
      distance,
      this._currentPolarAngle,
      this.controls.getAzimuthalAngle()
    );

    this.controls.minPolarAngle = this._currentPolarAngle;
    this.controls.maxPolarAngle = this._currentPolarAngle;
    this.camera.position.copy(new THREE.Vector3().setFromSpherical(spherical).add(target));
    this._clampCameraBounds();
  }

  _resize() {
    if (!this.renderer) return;
    this.camera.aspect = this.sizes.width / this.sizes.height;
    this.camera.updateProjectionMatrix();
    this.renderer.setSize(this.sizes.width, this.sizes.height);
    this.renderer.setPixelRatio(this.sizes.pixelRatio);
    if (this.map) this.map.refreshViewportScale();
  }

  _tick() {
    if (!this.renderer || !this._visible) return;
    // 地图建好前不渲染空场景，避免与首页入场动画抢主线程。
    if (!this.map) return;

    if (!this._revealStarted) {
      // 构建过程中持续渲染（让陆续生成的省界出现）；构建完成后再补渲几帧即停。
      const built = this.map._built;
      if (!built) {
        this._postBuildFrames = 0;
        if (this.controls) this.controls.update();
        this.renderer.render(this.scene, this.camera);
      } else if ((this._postBuildFrames || 0) < 2) {
        this._postBuildFrames = (this._postBuildFrames || 0) + 1;
        if (this.controls) this.controls.update();
        this.renderer.render(this.scene, this.camera);
      }
      return;
    }

    if (this.controls) {
      this.controls.update();
      if (!this._rightDragging) this._syncTiltWithDistance();
    }
    if (this.map) this.map.update(this.time.elapsed, this.time.delta);
    this._emitHoverPreview();
    this.renderer.render(this.scene, this.camera);
  }

  /**
   * 主题换色：传 CSS 变量解析出的颜色给地图。
   * @param {Object} colors { ink, paper, accent, fill, border, particle }
   */
  setTheme(colors) {
    this._theme = colors;
    if (this.map) this.map.setTheme(colors);
  }

  revealMapFill() {
    this._mapFillRequested = true;
    this._revealStarted = true;
    if (!this.map) return Promise.resolve();
    return this.map.revealFill();
  }

  revealMapContent(options = {}) {
    const animateView = options.animateView !== false;
    this._mapContentRequested = true;
    this._pendingRevealOptions = { animateView };
    this._revealStarted = true;
    if (!this.map) return Promise.resolve();
    if (this._mapContentPromise) return this._mapContentPromise;

    const fillPromise = this.map.revealFill();
    const markerPromise = this.map.dropMarkers();
    const viewPromise = markerPromise.then(() =>
      animateView ? this.animateToMaxZoom() : Promise.resolve()
    );

    this._mapContentPromise = Promise.all([fillPromise, viewPromise])
      .then(() => {
        this._mapContentPromise = null;
      });
    return this._mapContentPromise;
  }

  /** 点击首页进入地图时，推进到滚轮可达的最大放大视野。 */
  animateToMaxZoom() {
    if (!this.controls || !this.camera) return Promise.resolve();
    const target = this.controls.target.clone();
    const offset = this.camera.position.clone().sub(target);
    if (offset.lengthSq() < 0.0001) return Promise.resolve();
    const cameraPosition = target
      .clone()
      .add(offset.normalize().multiplyScalar(this.controls.minDistance));

    this.controls.enabled = false;
    return new Promise((resolve) => {
      if (this._zoomTween) this._zoomTween.kill();
      this._zoomTween = gsap.to(this.camera.position, {
        x: cameraPosition.x,
        y: cameraPosition.y,
        z: cameraPosition.z,
        duration: 1.25,
        ease: "power2.inOut",
        onUpdate: () => this.controls && this.controls.update(),
        onComplete: () => {
          this._zoomTween = null;
          if (!this.controls) {
            resolve();
            return;
          }
          this.controls.enabled = true;
          this._targetPolarAngle = this._angledPolarAngle;
          this._syncTiltWithDistance();
          this.controls.update();
          resolve();
        },
      });
    });
  }

  /** 路由有 gl meta → 显示场景；无 → 隐藏（停止渲染省开销）。 */
  setVisible(visible) {
    this._visible = visible;
    if (this.canvas) this.canvas.style.opacity = visible ? "1" : "0";
    if (!visible && this.canvas) this.canvas.style.filter = "";
    if (!visible && this.map) this.map.clearPointer();
    if (!visible) this._clearHoverPreview();
  }

  /** 内容页淡化场景作为背景。 */
  setFaded(faded) {
    this._faded = faded;
    if (faded) this._clearHoverPreview();
    if (faded && this.map) this.map.clearPointer();
    if (this.canvas) {
      gsap.to(this.canvas.style, {
        // 用 CSS 透明度近似原 fadedScene。
        opacity: faded ? 0.25 : 1,
        duration: 0.6,
      });
      this.canvas.style.filter = faded ? "blur(8px)" : "";
    }
  }

  /** 回到地图初始视角（项目库等总览页使用）。 */
  resetView() {
    if (!this.controls || !this.camera) return;
    const view = this._initialMapView();
    const target = view.target.clone();
    const cameraPosition = target.clone().add(view.offset);

    this.controls.enabled = false;
    this._minMapDistance = view.minDistance;
    this.controls.minDistance = view.minDistance;
    this.controls.maxDistance = view.maxDistance;

    gsap.to(this.controls.target, {
      x: target.x,
      y: target.y,
      z: target.z,
      duration: 1.1,
      ease: "power2.inOut",
      onUpdate: () => this.controls && this.controls.update(),
    });
    gsap.to(this.camera.position, {
      x: cameraPosition.x,
      y: cameraPosition.y,
      z: cameraPosition.z,
      duration: 1.1,
      ease: "power2.inOut",
      onUpdate: () => this.controls && this.controls.update(),
      onComplete: () => {
        if (!this.controls) return;
        this.controls.enabled = true;
        this._currentPolarAngle = this._angledPolarAngle;
        this._targetPolarAngle = this._angledPolarAngle;
        this.controls.minPolarAngle = this._angledPolarAngle;
        this.controls.maxPolarAngle = this._angledPolarAngle;
        this.controls.update();
      },
    });
  }

  /** 取景到某地点（点击针/详情页进入时）。与轨道控制器共存。 */
  focusLocation(id) {
    if (!this.map || !this.controls || !this.camera) return Promise.resolve();
    const loc = (this.locations || []).find((l) => l.id === id);
    if (!loc) return Promise.resolve();

    // 注视点：优先针的基座世界坐标，缺则省质心。
    const marker = this.map.markerByLocationId.get(id);
    let target;
    if (marker) {
      target = marker.baseWorldPosition;
    } else {
      const province = this.map.byProvinceName.get(loc.province);
      if (!province) return Promise.resolve();
      target = province.centroid.clone().add(this.map.container.position);
    }

    this.controls.enabled = false;
    if (this._focusTargetTween) this._focusTargetTween.kill();
    if (this._focusCameraTween) this._focusCameraTween.kill();

    this._focusTargetTween = gsap.to(this.controls.target, {
      x: target.x,
      y: target.y,
      z: target.z,
      duration: 1.4,
      ease: "power2.inOut",
      onUpdate: () => this.controls && this.controls.update(),
    });
    return new Promise((resolve) => {
      this._focusCameraTween = gsap.to(this.camera.position, {
        x: target.x,
        y: target.y + 4 + (loc.cameraElevation || 0) * 6,
        z: target.z + 4,
        duration: 1.4,
        ease: "power2.inOut",
        onUpdate: () => this.controls && this.controls.update(),
        onComplete: () => {
          this._focusTargetTween = null;
          this._focusCameraTween = null;
          if (this.controls) {
            this.controls.enabled = true;
            this.controls.target.y = 0;
            this._currentPolarAngle = this.controls.getPolarAngle();
            this._syncTiltWithDistance();
            this.controls.update();
          }
          resolve();
        },
      });
    });
  }

  destroy() {
    this._clearHoverPreview();
    if (this._preventContextMenu && this.canvas) {
      this.canvas.removeEventListener("contextmenu", this._preventContextMenu);
    }
    if (this._onPointerDownYaw && this.canvas) {
      this.canvas.removeEventListener("pointerdown", this._onPointerDownYaw);
    }
    if (this._onPointerMoveYaw) {
      window.removeEventListener("pointermove", this._onPointerMoveYaw);
    }
    if (this._onPointerUpYaw) {
      window.removeEventListener("pointerup", this._onPointerUpYaw);
    }
    if (this._onParticlePointerMove && this.canvas) {
      this.canvas.removeEventListener("pointermove", this._onParticlePointerMove);
    }
    if (this._onParticlePointerLeave && this.canvas) {
      this.canvas.removeEventListener("pointerleave", this._onParticlePointerLeave);
    }
    if (this.time) this.time.destroy();
    if (this.sizes) this.sizes.destroy();
    if (this.controls) this.controls.dispose();
    if (this.map) this.map.destroy();
    if (this.renderer) this.renderer.dispose();
    this.mounted = false;
    instance = null;
  }
}

export default function getExperience() {
  if (!instance) instance = new Experience();
  return instance;
}
