// 智能滚动条：模板上标了 .smart-scrollbar 的页面级滚动容器静止时不显示滚动条，
// 滚动期间短暂浮现，桌面与移动端表现一致（内容恰好一屏时不再常驻一条竖条）。
// 宿主壳组件（AppShell / UnauthApp / ConsoleShell）mixins 本文件即可。

const IDLE_MS = 600;

export default {
  mounted() {
    window.addEventListener("scroll", this.onSmartScroll, true);
  },
  beforeDestroy() {
    window.removeEventListener("scroll", this.onSmartScroll, true);
    clearTimeout(this._scrollIdleTimer);
    if (this._scrollActiveEl) this._scrollActiveEl.classList.remove("is-scrolling");
  },
  methods: {
    onSmartScroll(event) {
      const el = event.target;
      if (!el || !el.classList || !el.classList.contains("smart-scrollbar")) return;
      // 同一时刻只有一个容器在滚，换容器时先收掉上一个的状态。
      if (this._scrollActiveEl && this._scrollActiveEl !== el) {
        this._scrollActiveEl.classList.remove("is-scrolling");
      }
      this._scrollActiveEl = el;
      el.classList.add("is-scrolling");
      clearTimeout(this._scrollIdleTimer);
      this._scrollIdleTimer = setTimeout(() => {
        el.classList.remove("is-scrolling");
        if (this._scrollActiveEl === el) this._scrollActiveEl = null;
      }, IDLE_MS);
    },
  },
};
