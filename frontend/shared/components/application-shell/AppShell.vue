<template>
  <div id="shell">
    <!-- 持久全屏 WebGL 画布（场景常驻，页面叠加其上）。 -->
    <canvas ref="webgl" class="webgl"></canvas>
    <AppMenu v-if="!hideMenu" />
    <transition name="fade" mode="out-in">
      <router-view
        class="page-layer smart-scrollbar"
        @enter-map="handleEnterMap"
        @home-intro-ready="handleHomeIntroReady"
      />
    </transition>
    <div class="backdrop-filter-primer" aria-hidden="true"></div>
    <transition name="map-empty">
      <aside v-if="showPublicMapEmpty" class="map-empty-state" aria-live="polite">
        <h2>{{ $t("portal.publicMap.emptyTitle") }}</h2>
        <p>{{ $t("portal.publicMap.emptyBody") }}</p>
      </aside>
    </transition>
    <MapHoverPreview
      :preview="hoverCard"
      :preview-style="hoverPreviewStyle"
    />
    <MapDockPanel
      :dock="dockData"
      @close="closeDockPanel"
      @select-project="selectDockProject"
      @open-project="openDockProject"
      @open-apply="openDockApply"
    />
  </div>
</template>

<script>
// 应用壳：挂载 Experience、注入点击针→停靠面板、按 route.meta.gl 控制场景显隐/淡化。
import AppMenu from "../navigation/AppMenu.vue";
import { getTheme, onThemeChange, readMapColors } from "../../theme.js";
import MapDockPanel from "../map-overlays/MapDockPanel.vue";
import MapHoverPreview from "../map-overlays/MapHoverPreview.vue";
import mapHoverDataMixin from "../map-overlays/mapHoverDataMixin.js";
import mapPreviewLayoutMixin from "../map-overlays/mapPreviewLayoutMixin.js";
import smartScrollbarMixin from "../behaviors/smartScrollbarMixin.js";
import { ROUTE } from "../../router/route-names.js";

export default {
  name: "AppShell",
  components: {
    AppMenu,
    MapDockPanel,
    MapHoverPreview,
  },
  mixins: [mapHoverDataMixin, mapPreviewLayoutMixin, smartScrollbarMixin],
  data() {
    return {
      experience: null,
      hoverPreview: null,
      dockPanel: null,
      focusingPointId: null,
      focusedRouteProjectId: null,
      theme: getTheme(),
      mapContentVisible: false,
      publicMapDataState: { loading: true, empty: false, error: null },
    };
  },
  async mounted() {
    this.setVh();
    window.addEventListener("resize", this.setVh);
    window.addEventListener("focus", this.refreshMapOnFocus);
    document.addEventListener("visibilitychange", this.refreshMapOnVisibility);
    // 审核通过会自动上图；定时检查公开地图数据，有变化就重建地图。
    this._mapRefreshTimer = window.setInterval(() => {
      if (!document.hidden) this.refreshPublicMap();
    }, 15000);

    // 主题切换时，重新读 CSS 变量并扇出到 3D 地图。
    this._offTheme = onThemeChange((theme) => {
      this.theme = theme;
      this.$nextTick(() => this.experience?.setTheme(readMapColors()));
    });
    await this.ensureScene();
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.setVh);
    window.removeEventListener("focus", this.refreshMapOnFocus);
    document.removeEventListener("visibilitychange", this.refreshMapOnVisibility);
    if (this._mapRefreshTimer) window.clearInterval(this._mapRefreshTimer);
    if (this.experience) this.experience.setHoverHandler(null);
    if (this.experience) this.experience.setMapDataStateHandler(null);
    if (this._offTheme) this._offTheme();
  },
  watch: {
    showPublicMapError(value) {
      if (value) this.$notify(this.$t("portal.publicMap.errorBody"));
    },
    async $route() {
      await this.ensureScene();
      this.applyRouteScene(this.$route);
      if (this.$route.meta && this.$route.meta.gl) this.refreshPublicMap();
    },
  },
  computed: {
    hideMenu() {
      return !!(this.$route.meta && this.$route.meta.hideMenu);
    },
    isMapOnlyHome() {
      return (
        this.$route.name === ROUTE.portal.home &&
        this.$route.query &&
        this.$route.query.map === "1"
      );
    },
    isPublicMapOpen() {
      return this.$route.name === ROUTE.portal.home && (this.mapContentVisible || this.isMapOnlyHome);
    },
    showPublicMapEmpty() {
      return (
        this.isPublicMapOpen &&
        !this.publicMapDataState.loading &&
        this.publicMapDataState.empty &&
        !this.publicMapDataState.error
      );
    },
    showPublicMapError() {
      return (
        this.isPublicMapOpen &&
        !this.publicMapDataState.loading &&
        !!this.publicMapDataState.error
      );
    },
  },
  methods: {
    async ensureScene() {
      if (this.experience || !this.$route.meta.gl) return;
      if (this._sceneLoading) return this._sceneLoading;
      this._sceneLoading = this.mountScene().catch(() => {
        this.publicMapDataState = { loading: false, empty: false, error: true };
      }).finally(() => { this._sceneLoading = null; });
      return this._sceneLoading;
    },
    async mountScene() {
    const { default: getExperience } = await import("../../three/index.js");
    if (this._isDestroyed || this._isBeingDestroyed) return;
    this.experience = getExperience();
    // 点击针不再直接进详情页：打开右侧停靠面板，取景时把针偏到画面左侧。
    this.experience.setSelectHandler(async (point) => {
      if (!point || this.focusingPointId) return;
      this.focusingPointId = point.id;
      this.hoverPreview = null;
      this.openDockPanel(point);
      try {
        await this.experience.focusPoint(point.id, { lateralFraction: 1 / 6 });
      } finally {
        this.focusingPointId = null;
      }
    });
    this.experience.setHoverHandler(this.setHoverPreview);
    this.experience.setMapDataStateHandler((state) => {
      this.publicMapDataState = state;
    });
    // 先把当前主题颜色给 Three（mount 内会在地图建好后应用）。
    this.experience.setTheme(readMapColors());
    this.experience.mount(this.$refs.webgl);
    this.applyRouteScene(this.$route);

      if (this._homeIntroReady) this.handleHomeIntroReady();
    },
    setVh() {
      document.documentElement.style.setProperty(
        "--vh",
        `${window.innerHeight * 0.01}px`
      );
    },
    refreshMapOnFocus() {
      this.refreshPublicMap();
    },
    refreshMapOnVisibility() {
      if (!document.hidden) this.refreshPublicMap();
    },
    async refreshPublicMap() {
      if (!this.experience || !(this.$route.meta && this.$route.meta.gl)) return;
      const changed = await this.experience.refreshPublicMapData();
      if (changed) {
        this.hoverPreview = null;
        this.dockPanel = null;
      }
    },
    async handleEnterMap() {
      await this.ensureScene();
      if (!this.experience) return;
      this.mapContentVisible = true;
      this.experience.revealMapContent();
    },
    handleHomeIntroReady() {
      this._homeIntroReady = true;
      if (!this.experience) return;
      const route = this.$route;
      const mapOnlyHome =
        route.name === ROUTE.portal.home && route.query && route.query.map === "1";
      if (route.name === ROUTE.portal.home && !mapOnlyHome) {
        this.experience.revealMapFill();
      }
    },
    openDockPanel(point) {
      const projects = point.projects || [];
      this.dockPanel = {
        point,
        activitiesByProjectId: this.experience.pointActivities(point),
        selectedProjectId: projects.length === 1 ? projects[0].id : null,
      };
    },
    closeDockPanel() {
      this.dockPanel = null;
    },
    selectDockProject(projectId) {
      if (!this.dockPanel) return;
      this.dockPanel = { ...this.dockPanel, selectedProjectId: projectId };
    },
    openDockProject(projectId) {
      // 先记聚焦项目：进入详情路由时 applyRouteScene 不再重复取景。
      this.focusedRouteProjectId = projectId;
      this.dockPanel = null;
      this.$router
        .push(this.$loc({ name: ROUTE.portal.projects.detail, params: { projectId } }))
        .catch(() => {});
    },
    openDockApply({ projectId, activityId }) {
      const pointId = this.dockPanel?.point.id;
      this.focusedRouteProjectId = projectId;
      this.dockPanel = null;
      this.$router
        .push(this.$loc({ name: ROUTE.portal.projects.apply, params: { projectId }, query: { ...(activityId ? { activityId } : {}), ...(pointId ? { pointId } : {}) } }))
        .catch(() => {});
    },
    applyRouteScene(route) {
      if (!this.experience) return;
      this.hoverPreview = null;
      this.dockPanel = null;
      const gl = !!(route.meta && route.meta.gl);
      const faded = !!(route.meta && route.meta.fadedScene);
      this.experience.setVisible(gl, faded);
      const isHome = route.name === ROUTE.portal.home;
      const mapOnlyHome = isHome && route.query && route.query.map === "1";
      this.mapContentVisible = !!mapOnlyHome;
      if (gl && (!isHome || mapOnlyHome)) {
        this.experience.revealMapContent({ animateView: !!mapOnlyHome });
      }
      const focusParam = route.meta && route.meta.mapFocusParam;
      const focusId = focusParam ? route.params[focusParam] : null;
      if (gl && route.meta && route.meta.resetMapView) {
        this.experience.resetView();
      } else if (gl && focusId && focusId !== this.focusedRouteProjectId) {
        this.experience.focusProject(focusId);
      } else if (focusId) {
        this.focusedRouteProjectId = null;
      }
    },
  },
};
</script>

<style scoped>
#shell {
  --map-panel-blur: 90px;
  position: fixed;
  inset: 0;
  width: 100%;
  height: 100%;
}
.webgl {
  position: fixed;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  z-index: 0;
  transition: opacity 0.5s, filter 0.6s;
  /* 触控手势交给 OrbitControls（单指旋转/双指缩放），避免与页面滚动冲突。 */
  touch-action: none;
}
.page-layer {
  position: absolute;
  inset: 0;
  z-index: 10;
  width: 100%;
  height: 100%;
  overflow-y: auto;
}
.backdrop-filter-primer {
  position: fixed;
  left: -1px;
  top: -1px;
  width: 1px;
  height: 1px;
  z-index: -1;
  pointer-events: none;
  opacity: 0.001;
  backdrop-filter: blur(var(--map-panel-blur)) saturate(1.18);
  -webkit-backdrop-filter: blur(var(--map-panel-blur)) saturate(1.18);
}
/* 地图空态/错误提示：实心 surface 卡，错误态仅换描边与标题色。 */
.map-empty-state {
  position: fixed;
  top: clamp(4.9rem, 8vh, 6.2rem);
  left: 50%;
  z-index: 12;
  width: max-content;
  max-width: calc(100vw - 2rem);
  padding: 0.96rem 1.5rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--surface);
  color: var(--ink);
  box-shadow: 0 8px 24px var(--shadow);
  pointer-events: none;
  text-align: center;
  transform: translateX(-50%);
}
.map-empty-state h2 {
  margin: 0;
  font-size: 1.12rem;
  line-height: 1.3;
  letter-spacing: 0;
  color: var(--ink);
  white-space: nowrap;
}
.map-empty-state p {
  margin: 0.48rem auto 0;
  max-width: none;
  font-size: 0.88rem;
  line-height: 1.5;
  color: var(--ink-secondary);
  white-space: nowrap;
}
.map-empty-state--error {
  border-color: var(--danger);
}
.map-empty-state--error h2 {
  color: var(--danger);
}
.map-empty-enter-active,
.map-empty-leave-active {
  transition: opacity 0.24s, transform 0.24s;
}
.map-empty-enter,
.map-empty-leave-to {
  opacity: 0;
  transform: translate(-50%, -0.5rem);
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}
.fade-enter,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 48rem) {
  .map-empty-state {
    top: 4.75rem;
    width: min(22rem, calc(100vw - 2rem));
    padding: 0.92rem 1rem;
  }
  .map-empty-state h2,
  .map-empty-state p {
    white-space: normal;
  }
  .map-empty-state p {
    max-width: 17rem;
    line-height: 1.58;
  }
}
</style>
