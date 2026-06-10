// 指针拾取 —— 提供 on(enter/leave/click) 事件模式。
// 命中目标来自各 Marker.interactiveMeshes（userData.marker）；城市针为可点目标。
import * as THREE from "three";
import EventEmitter from "../core/EventEmitter.js";

export default class Raycaster extends EventEmitter {
  constructor({ camera, domElement, getMeshes }) {
    super();
    this.camera = camera;
    this.domElement = domElement;
    this.getMeshes = getMeshes;
    this.raycaster = new THREE.Raycaster();
    this.pointer = new THREE.Vector2();
    this.current = null;

    this._onMove = this._onMove.bind(this);
    this._onClick = this._onClick.bind(this);
    this._onLeave = this._onLeave.bind(this);
    domElement.addEventListener("mousemove", this._onMove);
    domElement.addEventListener("click", this._onClick);
    domElement.addEventListener("mouseleave", this._onLeave);
  }

  _updatePointer(e) {
    const rect = this.domElement.getBoundingClientRect();
    this.pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
    this.pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
  }

  _intersect() {
    this.raycaster.setFromCamera(this.pointer, this.camera);
    const hits = this.raycaster.intersectObjects(this.getMeshes(), false);
    if (!hits.length) return null;
    return hits[0].object.userData.marker || null;
  }

  _onMove(e) {
    this._updatePointer(e);
    const hit = this._intersect();
    if (hit !== this.current) {
      if (this.current) this.trigger("leave", this.current);
      this.current = hit;
      if (hit) this.trigger("enter", hit);
      this.domElement.style.cursor = hit ? "pointer" : "";
    }
  }

  _onClick(e) {
    this._updatePointer(e);
    const hit = this._intersect();
    if (hit) this.trigger("click", hit);
  }

  _onLeave() {
    if (this.current) this.trigger("leave", this.current);
    this.current = null;
    this.domElement.style.cursor = "";
  }

  destroy() {
    this.domElement.removeEventListener("mousemove", this._onMove);
    this.domElement.removeEventListener("click", this._onClick);
    this.domElement.removeEventListener("mouseleave", this._onLeave);
    this.callbacks = {};
  }
}
