const REFRESH_INTERVAL = 15000;

// 页面只负责取数和应用结果。轮询保留当前内容，用户操作可以使在途请求失效。
export default {
  data() {
    return { loading: true, loadFailed: false, stale: false };
  },
  created() {
    this.load();
  },
  mounted() {
    this._refreshTimer = window.setInterval(this.refreshIfVisible, REFRESH_INTERVAL);
    document.addEventListener("visibilitychange", this.refreshIfVisible);
  },
  beforeDestroy() {
    window.clearInterval(this._refreshTimer);
    document.removeEventListener("visibilitychange", this.refreshIfVisible);
    this.cancelRefresh();
  },
  methods: {
    refreshIfVisible() {
      if (document.hidden || this._pendingLoad || this.refreshPaused) return;
      this.load(true);
    },
    cancelRefresh() {
      this._pendingLoad = null;
    },
    async load(background = false) {
      const request = {};
      this._pendingLoad = request;
      if (!background) {
        this.loading = true;
        this.stale = false;
      }
      try {
        const snapshot = await this.fetchSnapshot();
        if (request !== this._pendingLoad || (background && this.refreshPaused)) return;
        this.loadFailed = false;
        this.stale = false;
        this.applySnapshot(snapshot);
      } catch (error) {
        if (request !== this._pendingLoad) return;
        if (background && !this.loadFailed) this.stale = true;
        else this.loadFailed = true;
      } finally {
        if (request === this._pendingLoad) {
          this.loading = false;
          this._pendingLoad = null;
        }
      }
    },
  },
};
