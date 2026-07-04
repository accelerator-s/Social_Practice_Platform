<template>
  <div id="shell">
    <!-- 持久全屏 WebGL 画布（场景常驻，页面叠加其上）。 -->
    <canvas ref="webgl" class="webgl"></canvas>
    <AppMenu v-if="!hideMenu" />
    <transition name="fade" mode="out-in">
      <router-view
        class="page-layer"
        @enter-map="handleEnterMap"
        @home-intro-ready="handleHomeIntroReady"
      />
    </transition>
    <div class="backdrop-filter-primer" aria-hidden="true"></div>
    <MapHoverPreview
      :preview="hoverPreview"
      :preview-style="hoverPreviewStyle"
      @image-error="onHoverPreviewImageError"
    />
    <MapHoverDossier :dossier="hoverDossier" />
  </div>
</template>

<script>
// 应用壳：挂载 Experience、注入点击省份→路由、按 route.meta.gl 控制场景显隐/淡化。
import AppMenu from "../navigation/AppMenu.vue";
import {
  activityPlaceholderImage,
  isActivityPlaceholder as isActivityPlaceholderImage,
} from "../../data/media.js";
import { getTheme, onThemeChange, readMapColors } from "../../theme.js";
import MapHoverDossier from "../map-overlays/MapHoverDossier.vue";
import MapHoverPreview from "../map-overlays/MapHoverPreview.vue";
import mapHoverDataMixin from "../map-overlays/mapHoverDataMixin.js";
import mapPreviewLayoutMixin from "../map-overlays/mapPreviewLayoutMixin.js";
import { ROUTE } from "../../router/route-names.js";

export default {
  name: "AppShell",
  components: {
    AppMenu,
    MapHoverDossier,
    MapHoverPreview,
  },
  mixins: [mapHoverDataMixin, mapPreviewLayoutMixin],
  data() {
    return {
      experience: null,
      hoverPreview: null,
      focusingLocationId: null,
      focusedRouteLocationId: null,
      theme: getTheme(),
    };
  },
  async mounted() {
    this.setVh();
    window.addEventListener("resize", this.setVh);

    const { default: getExperience } = await import("../../three/index.js");
    this.experience = getExperience();
    this.experience.setSelectHandler(async (location) => {
      if (!location || this.focusingLocationId) return;
      this.focusingLocationId = location.id;
      this.hoverPreview = null;
      try {
        await this.experience.focusLocation(location.id);
        this.focusedRouteLocationId = location.id;
        await this.$router
          .push(this.$loc({ name: ROUTE.portal.projects.detail, params: { projectId: location.id } }))
          .catch(() => {});
      } finally {
        this.focusingLocationId = null;
      }
    });
    this.experience.setHoverHandler(this.setHoverPreview);
    // 先把当前主题颜色给 Three（mount 内会在地图建好后应用）。
    this.experience.setTheme(readMapColors());
    this.experience.mount(this.$refs.webgl);
    this.applyRouteScene(this.$route);

    // 主题切换时，重新读 CSS 变量并扇出到 3D 地图。
    this._offTheme = onThemeChange((theme) => {
      this.theme = theme;
      if (
        this.hoverPreview &&
        isActivityPlaceholderImage(this.hoverPreview.image)
      ) {
        this.hoverPreview = {
          ...this.hoverPreview,
          image: activityPlaceholderImage(theme),
        };
      }
      this.$nextTick(() => this.experience.setTheme(readMapColors()));
    });
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.setVh);
    if (this.experience) this.experience.setHoverHandler(null);
    if (this._offTheme) this._offTheme();
  },
  watch: {
    $route(to) {
      this.applyRouteScene(to);
    },
  },
  computed: {
    hideMenu() {
      return !!(this.$route.meta && this.$route.meta.hideMenu);
    },
  },
  methods: {
    setVh() {
      document.documentElement.style.setProperty(
        "--vh",
        `${window.innerHeight * 0.01}px`
      );
    },
    handleEnterMap() {
      if (!this.experience) return;
      this.experience.revealMapContent();
    },
    handleHomeIntroReady() {
      if (!this.experience) return;
      const route = this.$route;
      const mapOnlyHome =
        route.name === ROUTE.portal.home && route.query && route.query.map === "1";
      if (route.name === ROUTE.portal.home && !mapOnlyHome) {
        this.experience.revealMapFill();
      }
    },
    applyRouteScene(route) {
      if (!this.experience) return;
      this.hoverPreview = null;
      const gl = !!(route.meta && route.meta.gl);
      const faded = !!(route.meta && route.meta.fadedScene);
      this.experience.setVisible(gl);
      this.experience.setFaded(faded);
      const isHome = route.name === ROUTE.portal.home;
      const mapOnlyHome = isHome && route.query && route.query.map === "1";
      if (gl && (!isHome || mapOnlyHome)) {
        this.experience.revealMapContent({ animateView: !!mapOnlyHome });
      }
      const focusParam = route.meta && route.meta.mapFocusParam;
      const focusId = focusParam ? route.params[focusParam] : null;
      if (gl && route.meta && route.meta.resetMapView) {
        this.experience.resetView();
      } else if (gl && focusId && focusId !== this.focusedRouteLocationId) {
        this.experience.focusLocation(focusId);
      } else if (focusId) {
        this.focusedRouteLocationId = null;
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
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}
.fade-enter,
.fade-leave-to {
  opacity: 0;
}
</style>
