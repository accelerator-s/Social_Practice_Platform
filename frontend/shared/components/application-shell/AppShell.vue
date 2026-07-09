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
    <transition name="map-empty">
      <aside v-if="showPublicMapEmpty" class="map-empty-state" aria-live="polite">
        <h2>{{ $t("portal.publicMap.emptyTitle") }}</h2>
        <p>{{ $t("portal.publicMap.emptyBody") }}</p>
      </aside>
    </transition>
    <transition name="map-empty">
      <aside v-if="showPublicMapError" class="map-empty-state map-empty-state--error" aria-live="polite">
        <h2>{{ $t("portal.publicMap.errorTitle") }}</h2>
        <p>{{ $t("portal.publicMap.errorBody") }}</p>
      </aside>
    </transition>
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
      mapContentVisible: false,
      publicMapDataState: { loading: true, empty: false, error: null },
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
    this.experience.setMapDataStateHandler((state) => {
      this.publicMapDataState = state;
    });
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
    if (this.experience) this.experience.setMapDataStateHandler(null);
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
    setVh() {
      document.documentElement.style.setProperty(
        "--vh",
        `${window.innerHeight * 0.01}px`
      );
    },
    handleEnterMap() {
      if (!this.experience) return;
      this.mapContentVisible = true;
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
      this.mapContentVisible = !!mapOnlyHome;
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
.map-empty-state {
  --state-accent: var(--pencil);
  --state-background: color-mix(in srgb, var(--surface) 88%, transparent);
  --state-border: color-mix(in srgb, var(--state-accent) 28%, transparent);
  position: fixed;
  top: clamp(4.9rem, 8vh, 6.2rem);
  left: 50%;
  z-index: 12;
  width: max-content;
  max-width: calc(100vw - 2rem);
  padding: 0.96rem 1.5rem;
  border: 1px solid var(--state-border);
  border-radius: 0.5rem;
  background: var(--state-background);
  color: var(--ink);
  box-shadow:
    0 0.9rem 2.2rem color-mix(in srgb, var(--shadow) 74%, transparent),
    inset 0 1px 0 color-mix(in srgb, #ffffff 34%, transparent);
  backdrop-filter: blur(24px) saturate(1.02);
  -webkit-backdrop-filter: blur(24px) saturate(1.02);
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
  color: color-mix(in srgb, var(--ink) 76%, transparent);
  white-space: nowrap;
}
.map-empty-state--error {
  --state-accent: var(--danger);
  --state-background: color-mix(in srgb, var(--surface) 92%, #f6ebe6);
  --state-border: color-mix(in srgb, var(--danger) 58%, transparent);
  color: color-mix(in srgb, var(--danger) 72%, var(--ink));
  box-shadow:
    0 0.95rem 2.25rem color-mix(in srgb, var(--danger) 16%, transparent),
    inset 0 1px 0 color-mix(in srgb, #ffffff 36%, transparent);
}
.map-empty-state--error h2 {
  color: color-mix(in srgb, var(--danger) 72%, var(--ink));
}
.map-empty-state--error p {
  color: color-mix(in srgb, var(--ink) 74%, transparent);
}
:root[data-theme="dark"] .map-empty-state {
  --state-background: color-mix(in srgb, var(--surface) 76%, transparent);
  --state-border: color-mix(in srgb, var(--state-accent) 34%, transparent);
  box-shadow:
    0 0.95rem 2.35rem rgba(0, 0, 0, 0.46),
    inset 0 1px 0 color-mix(in srgb, #ffffff 10%, transparent);
}
:root[data-theme="dark"] .map-empty-state--error {
  --state-accent: var(--danger);
  --state-background: color-mix(in srgb, var(--surface) 78%, #3a211d);
  --state-border: color-mix(in srgb, var(--danger) 52%, transparent);
  color: color-mix(in srgb, var(--danger) 74%, var(--ink));
  box-shadow:
    0 1rem 2.5rem rgba(0, 0, 0, 0.52),
    0 0 1.4rem color-mix(in srgb, var(--danger) 10%, transparent),
    inset 0 1px 0 color-mix(in srgb, #ffffff 12%, transparent);
}
:root[data-theme="dark"] .map-empty-state--error h2 {
  color: color-mix(in srgb, var(--danger) 74%, var(--ink));
}
:root[data-theme="dark"] .map-empty-state--error p {
  color: color-mix(in srgb, var(--ink) 74%, transparent);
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
