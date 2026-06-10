<template>
  <div id="shell">
    <!-- 持久全屏 WebGL 画布（场景常驻，页面叠加其上）。 -->
    <canvas ref="webgl" class="webgl"></canvas>
    <AppMenu />
    <transition name="fade" mode="out-in">
      <router-view class="page-layer" @enter-map="handleEnterMap" />
    </transition>
    <transition name="map-preview">
      <aside
        v-if="hoverPreview"
        :key="hoverPreview.key"
        class="map-hover-preview"
        :style="hoverPreviewStyle"
      >
        <div
          class="map-hover-preview__image"
          :class="{ 'is-placeholder': hoverPreview.imageFailed }"
        >
          <img
            v-if="hoverPreview.image && !hoverPreview.imageFailed"
            :src="hoverPreview.image"
            :alt="`${hoverPreview.location.name}活动图片`"
            @error="onHoverPreviewImageError"
          />
          <span v-else>{{ hoverPreview.location.name }}</span>
        </div>
        <div class="map-hover-preview__body">
          <p class="map-hover-preview__place">{{ hoverPreview.location.name }}</p>
          <h2>{{ hoverPreview.activity.title }}</h2>
          <p
            v-if="hoverPreview.hasMoreActivities"
            class="map-hover-preview__more"
          >
            这里还有其他活动
          </p>
        </div>
      </aside>
    </transition>
  </div>
</template>

<script>
// 应用壳：挂载 Experience、注入点击省份→路由、按 route.meta.gl 控制场景显隐/淡化。
import AppMenu from "./components/AppMenu.vue";
import { onThemeChange, readMapColors } from "./theme.js";
import {
  DEFAULT_ACTIVITY_IMAGE,
  hoverImageCandidates,
} from "./data/media.js";

export default {
  name: "App",
  components: { AppMenu },
  metaInfo: {
    title: "交我实践·知行山海",
    htmlAttrs: { lang: "zh-CN" },
  },
  data() {
    return {
      experience: null,
      hoverPreview: null,
      focusingLocationId: null,
      focusedRouteLocationId: null,
    };
  },
  computed: {
    hoverPreviewStyle() {
      if (!this.hoverPreview || typeof window === "undefined") return {};
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const isMobile = vw <= 768;
      const margin = isMobile ? 14 : 24;
      const availableWidth = Math.max(160, vw - margin * 2);
      const width = Math.min(availableWidth, isMobile ? 252 : 304);
      const estimatedHeight = isMobile ? 214 : 246;
      const offset = isMobile ? 12 : 18;
      let left = this.hoverPreview.x + offset;
      if (left + width > vw - margin) {
        left = this.hoverPreview.x - width - offset;
      }
      left = this.clamp(left, margin, vw - margin - width);
      const topLimit = isMobile ? 68 : 76;
      let top = this.hoverPreview.y - estimatedHeight / 2;
      top = this.clamp(top, topLimit, vh - margin - estimatedHeight);

      return {
        left: `${left}px`,
        top: `${top}px`,
        width: `${width}px`,
      };
    },
  },
  async mounted() {
    this.setVh();
    window.addEventListener("resize", this.setVh);

    const { default: getExperience } = await import("./three/index.js");
    this.experience = getExperience();
    this.experience.setSelectHandler(async (location) => {
      if (!location || this.focusingLocationId) return;
      this.focusingLocationId = location.id;
      this.hoverPreview = null;
      try {
        await this.experience.focusLocation(location.id);
        this.focusedRouteLocationId = location.id;
        await this.$router
          .push({ name: "ProjectDetail", params: { id: location.id } })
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
    this._offTheme = onThemeChange(() => {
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
  methods: {
    clamp(value, min, max) {
      return Math.min(Math.max(value, min), Math.max(min, max));
    },
    setVh() {
      document.documentElement.style.setProperty(
        "--vh",
        `${window.innerHeight * 0.01}px`
      );
    },
    hoverPreviewImageCandidates(payload) {
      const activity = payload.activity || {};
      return hoverImageCandidates(activity);
    },
    resolveHoverPreviewImage(payload) {
      return this.hoverPreviewImageCandidates(payload)[0] || "";
    },
    setHoverPreview(payload) {
      if (!payload || !payload.activity || !payload.location || !payload.screen) {
        this.hoverPreview = null;
        return;
      }
      const key = `${payload.location.id}:${payload.activity.id}`;
      const image = this.resolveHoverPreviewImage(payload);
      const keepImageState =
        this.hoverPreview &&
        this.hoverPreview.key === key &&
        this.hoverPreview.image === image;

      this.hoverPreview = {
        key,
        location: payload.location,
        activity: payload.activity,
        hasMoreActivities: payload.hasMoreActivities,
        activityCount: payload.activityCount,
        image,
        imageFailed: keepImageState ? this.hoverPreview.imageFailed : false,
        x: payload.screen.x,
        y: payload.screen.y,
      };
    },
    onHoverPreviewImageError() {
      if (!this.hoverPreview || !this.hoverPreview.image) return;
      const image =
        this.hoverPreview.image === DEFAULT_ACTIVITY_IMAGE
          ? ""
          : DEFAULT_ACTIVITY_IMAGE;
      this.hoverPreview = {
        ...this.hoverPreview,
        image,
        imageFailed: !image,
      };
    },
    handleEnterMap() {
      if (!this.experience) return;
      this.experience.revealMapContent();
    },
    applyRouteScene(route) {
      if (!this.experience) return;
      this.hoverPreview = null;
      const gl = !!(route.meta && route.meta.gl);
      const faded = !!(route.meta && route.meta.fadedScene);
      this.experience.setVisible(gl);
      this.experience.setFaded(faded);
      const mapOnlyHome =
        route.name === "Home" && route.query && route.query.map === "1";
      if (gl && route.name === "Home" && !mapOnlyHome) {
        this.experience.revealMapFill();
      } else if (gl && (route.name !== "Home" || mapOnlyHome)) {
        this.experience.revealMapContent({ animateView: !!mapOnlyHome });
      }
      if (gl && route.meta && route.meta.resetMapView) {
        this.experience.resetView();
      } else if (
        gl &&
        route.params &&
        route.params.id &&
        route.params.id !== this.focusedRouteLocationId
      ) {
        this.experience.focusLocation(route.params.id);
      } else if (route.params && route.params.id) {
        this.focusedRouteLocationId = null;
      }
    },
  },
};
</script>

<style scoped>
#shell {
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
.map-hover-preview {
  position: fixed;
  z-index: 15;
  pointer-events: none;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--pencil) 20%, transparent);
  border-radius: 8px;
  background: color-mix(in srgb, var(--surface) 86%, transparent);
  box-shadow: 0 1rem 2.6rem var(--shadow);
  color: var(--ink);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  transform-origin: 1.4rem 50%;
  will-change: transform, opacity, filter;
}
.map-hover-preview::before {
  content: "";
  position: absolute;
  inset: 0;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: inherit;
  pointer-events: none;
}
.map-hover-preview__image {
  position: relative;
  height: 9.2rem;
  overflow: hidden;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--pencil) 16%, transparent), transparent 56%),
    var(--placeholder);
}
.map-hover-preview__image img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
  transform: scale(1.04);
  transition: transform 0.8s ease;
}
.map-hover-preview__image span {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  font-family: "AaLaoFuZi", "ShipleyRegular", "SabonLTStd", serif;
  font-size: 2rem;
  letter-spacing: 0;
  color: var(--pencil);
}
.map-hover-preview__image.is-placeholder::after {
  content: "";
  position: absolute;
  inset: 18%;
  border: 1px solid color-mix(in srgb, var(--pencil) 26%, transparent);
}
.map-hover-preview__body {
  padding: 0.8rem 0.92rem 0.9rem;
}
.map-hover-preview__place {
  margin-bottom: 0.34rem;
  font-size: 0.72rem;
  letter-spacing: 0;
  color: var(--pencil);
}
.map-hover-preview h2 {
  font-size: 1.02rem;
  line-height: 1.38;
  font-weight: bold;
  letter-spacing: 0;
}
.map-hover-preview__more {
  margin-top: 0.5rem;
  font-size: 0.82rem;
  line-height: 1.4;
  color: color-mix(in srgb, var(--ink) 72%, transparent);
}
.map-preview-enter-active,
.map-preview-leave-active {
  transition: opacity 0.28s ease, transform 0.34s cubic-bezier(0.22, 1, 0.36, 1),
    filter 0.34s ease;
}
.map-preview-enter,
.map-preview-leave-to {
  opacity: 0;
  filter: blur(8px);
  transform: translate3d(0, 10px, 0) scale(0.96);
}
.map-preview-enter-to,
.map-preview-leave {
  opacity: 1;
  filter: blur(0);
  transform: translate3d(0, 0, 0) scale(1);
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
  .map-hover-preview__image {
    height: 7.2rem;
  }
  .map-hover-preview__body {
    padding: 0.72rem 0.8rem 0.78rem;
  }
  .map-hover-preview h2 {
    font-size: 0.94rem;
  }
  .map-hover-preview__more {
    font-size: 0.78rem;
  }
}
</style>
