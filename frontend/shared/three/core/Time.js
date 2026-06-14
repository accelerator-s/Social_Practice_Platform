// 渲染时钟 —— tick + requestAnimationFrame。
// 每帧 trigger("tick")，World/材质监听以推进 uTime 与动画。
import EventEmitter from "./EventEmitter.js";

export default class Time extends EventEmitter {
  constructor() {
    super();
    this.start = Date.now();
    this.current = this.start;
    this.elapsed = 0;
    this.delta = 16;
    this.frame = 0;
    this._running = true;
    this._raf = null;
    this.tick = this.tick.bind(this);
    this._raf = window.requestAnimationFrame(this.tick);
  }

  tick() {
    const now = Date.now();
    this.delta = now - this.current;
    this.current = now;
    this.elapsed = this.current - this.start;
    this.frame += 1;
    this.trigger("tick");
    if (this._running) this._raf = window.requestAnimationFrame(this.tick);
  }

  destroy() {
    this._running = false;
    if (this._raf) window.cancelAnimationFrame(this._raf);
    this.callbacks = {};
  }
}
