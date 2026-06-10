// 极简事件发射器 —— 供 Time/Sizes/Resources/Raycaster 复用 on/off/trigger。
export default class EventEmitter {
  constructor() {
    this.callbacks = {};
  }
  on(name, fn) {
    (this.callbacks[name] || (this.callbacks[name] = [])).push(fn);
    return this;
  }
  off(name, fn) {
    if (!this.callbacks[name]) return this;
    this.callbacks[name] = this.callbacks[name].filter((c) => c !== fn);
    return this;
  }
  trigger(name, ...args) {
    (this.callbacks[name] || []).forEach((fn) => fn(...args));
    return this;
  }
}
