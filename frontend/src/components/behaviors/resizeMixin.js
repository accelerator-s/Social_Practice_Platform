// 共享 resize mixin。组件定义 onResized(w, h) 即在窗口 resize 时被调用。
const listeners = new Set();
let raf = null;

function notify() {
  raf = null;
  const w = window.innerWidth;
  const h = window.innerHeight;
  listeners.forEach((fn) => fn(w, h));
}

window.addEventListener("resize", () => {
  if (raf) return;
  raf = window.requestAnimationFrame(notify);
});

export default {
  mounted() {
    if (typeof this.onResized === "function") {
      this._resizeHandler = this.onResized.bind(this);
      listeners.add(this._resizeHandler);
      this.onResized(window.innerWidth, window.innerHeight);
    }
  },
  beforeDestroy() {
    if (this._resizeHandler) listeners.delete(this._resizeHandler);
  },
};
