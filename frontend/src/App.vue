<template>
  <div id="shell">
    <!-- 持久全屏 WebGL 画布（场景常驻，页面叠加其上）。 -->
    <canvas ref="webgl" class="webgl"></canvas>
    <AppMenu />
    <transition name="fade" mode="out-in">
      <router-view
        class="page-layer"
        @enter-map="handleEnterMap"
        @home-intro-ready="handleHomeIntroReady"
      />
    </transition>
    <div class="backdrop-filter-primer" aria-hidden="true"></div>
    <transition name="map-preview">
      <aside
        v-if="hoverPreview"
        :key="hoverPreview.key"
        class="map-hover-preview"
        :style="hoverPreviewStyle"
      >
        <div
          class="map-hover-preview__image"
          :class="{ 'is-placeholder': isPlaceholderImage(hoverPreview.image) }"
        >
          <img
            v-if="hoverPreview.image"
            :src="hoverPreview.image"
            :alt="`${hoverPreview.location.name}活动图片`"
            @error="onHoverPreviewImageError"
          />
        </div>
        <div class="map-hover-preview__body">
          <h2>{{ hoverPreview.activity.title }}</h2>
        </div>
      </aside>
    </transition>
    <transition
      name="map-dossier"
      @before-enter="beforeMapDossierEnter"
      @enter="enterMapDossier"
      @leave="leaveMapDossier"
    >
      <div
        v-if="hoverDossier"
        :key="hoverDossier.key"
        class="map-hover-dossier"
      >
        <aside
          ref="panelLeft"
          class="map-info-panel map-info-panel--left"
        >
          <span class="map-info-panel__glass" aria-hidden="true"></span>
          <header class="map-info-panel__header">
            <BaseIcon name="pin" :size="16" />
            <span>地点概览</span>
          </header>
          <h3>{{ hoverDossier.locationName }}</h3>
          <p class="map-info-panel__meta">{{ hoverDossier.locationMeta }}</p>
          <div class="map-info-stats">
            <span>
              <strong>{{ hoverDossier.activityCount }}</strong>
              活动
            </span>
            <span>
              <strong>{{ hoverDossier.remainingTotal }}</strong>
              余量
            </span>
          </div>
          <p class="map-info-panel__summary">{{ hoverDossier.locationSummary }}</p>
        </aside>

        <aside
          ref="panelTop"
          class="map-info-panel map-info-panel--top"
        >
          <span class="map-info-panel__glass" aria-hidden="true"></span>
          <header class="map-info-panel__header">
            <BaseIcon name="calendar" :size="16" />
            <span>活动排期</span>
          </header>
          <ul class="map-schedule-list">
            <li
              v-for="item in hoverDossier.schedule"
              :key="item.id"
              :class="{ active: item.active }"
            >
              <span class="map-schedule-list__date">{{ item.dateRange }}</span>
              <strong>{{ item.title }}</strong>
              <em>{{ item.remainingLabel }}</em>
            </li>
          </ul>
          <p v-if="hoverDossier.hiddenActivityCount" class="map-info-panel__note">
            另有 {{ hoverDossier.hiddenActivityCount }} 项活动
          </p>
        </aside>

        <aside
          ref="panelMiddle"
          class="map-info-panel map-info-panel--middle"
        >
          <span class="map-info-panel__glass" aria-hidden="true"></span>
          <header class="map-info-panel__header">
            <BaseIcon :name="hoverDossier.categoryIcon" :size="16" />
            <span>当前活动</span>
          </header>
          <dl class="map-detail-list">
            <div>
              <dt>时间</dt>
              <dd>{{ hoverDossier.active.dateRange }}</dd>
            </div>
            <div>
              <dt>地点</dt>
              <dd>{{ hoverDossier.active.place }}</dd>
            </div>
            <div>
              <dt>名额</dt>
              <dd>{{ hoverDossier.active.quota }}</dd>
            </div>
          </dl>
        </aside>

        <aside
          ref="panelBottom"
          class="map-info-panel map-info-panel--bottom"
        >
          <span class="map-info-panel__glass" aria-hidden="true"></span>
          <header class="map-info-panel__header">
            <BaseIcon name="clipboard" :size="16" />
            <span>报名信息</span>
          </header>
          <div class="map-field-chips">
            <span
              v-for="field in hoverDossier.active.fields"
              :key="field"
            >
              {{ field }}
            </span>
          </div>
          <p class="map-info-panel__summary">{{ hoverDossier.active.description }}</p>
        </aside>
      </div>
    </transition>
  </div>
</template>

<script>
// 应用壳：挂载 Experience、注入点击省份→路由、按 route.meta.gl 控制场景显隐/淡化。
import gsap from "gsap";

import AppMenu from "./components/AppMenu.vue";
import BaseIcon from "./components/BaseIcon.vue";
import { getTheme, onThemeChange, readMapColors } from "./theme.js";
import {
  activityPlaceholderImage,
  hoverImageCandidates,
  isActivityPlaceholder as isActivityPlaceholderImage,
} from "./data/media.js";

export default {
  name: "App",
  components: { AppMenu, BaseIcon },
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
      theme: getTheme(),
    };
  },
  computed: {
    hoverDossier() {
      if (!this.hoverPreview) return null;
      return this.buildHoverDossier(this.hoverPreview);
    },
    hoverPreviewStyle() {
      if (!this.hoverPreview || typeof window === "undefined") return {};
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const isMobile = vw <= 768;
      const margin = isMobile ? 14 : 24;
      const availableWidth = Math.max(160, vw - margin * 2);
      const width = Math.min(availableWidth, isMobile ? 230 : 258);
      const estimatedHeight = isMobile ? 174 : 196;
      const offset = isMobile ? 6 : 9;
      const topLimit = isMobile ? 68 : 76;
      const minLeft = margin;
      const maxLeft = vw - margin - width;
      const maxTop = vh - margin - estimatedHeight;
      const focusSafeRect = this.focusLabelSafeRect(20);
      const anchor = focusSafeRect || this.pointSafeRect(
        this.hoverPreview.x,
        this.hoverPreview.y,
        isMobile ? 44 : 56
      );
      const obstacles = this.previewObstacleRects(isMobile, vw, vh, 14);
      const candidates = this.hoverPreviewPositionCandidates(
        anchor,
        width,
        estimatedHeight,
        offset,
        isMobile,
        vw,
        vh,
        margin
      );
      const best = candidates
        .map((candidate) => {
          const left = this.clamp(candidate.left, minLeft, maxLeft);
          const top = this.clamp(candidate.top, topLimit, maxTop);
          const rect = {
            left,
            top,
            right: left + width,
            bottom: top + estimatedHeight,
          };
          const labelOverlap = focusSafeRect
            ? this.overlapArea(rect, focusSafeRect)
            : 0;
          const panelOverlap = obstacles.reduce(
            (sum, obstacle) => sum + this.overlapArea(rect, obstacle),
            0
          );
          const distance =
            Math.abs(left - candidate.left) +
            Math.abs(top - candidate.top);
          return {
            left,
            top,
            score:
              panelOverlap * 50000 +
              labelOverlap * 50000 +
              candidate.rank * 100000 +
              distance,
          };
        })
        .sort((a, b) => a.score - b.score)[0] || {
        left: this.clamp(anchor.x - width / 2, minLeft, maxLeft),
        top: this.clamp(anchor.top - estimatedHeight - offset, topLimit, maxTop),
      };

      return {
        left: `${best.left}px`,
        top: `${best.top}px`,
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
  methods: {
    clamp(value, min, max) {
      return Math.min(Math.max(value, min), Math.max(min, max));
    },
    focusLabelSafeRect(padding = 16) {
      const box = this.hoverPreview && this.hoverPreview.focusLabelBox;
      if (!box) return null;
      return {
        x: box.x,
        y: box.y,
        width: box.width + padding * 2,
        height: box.height + padding * 2,
        left: box.left - padding,
        top: box.top - padding,
        right: box.right + padding,
        bottom: box.bottom + padding,
      };
    },
    pointSafeRect(x, y, size = 48) {
      const half = size / 2;
      return {
        x,
        y,
        width: size,
        height: size,
        left: x - half,
        top: y - half,
        right: x + half,
        bottom: y + half,
      };
    },
    rectFromBounds(left, top, width, height) {
      return {
        left,
        top,
        width,
        height,
        right: left + width,
        bottom: top + height,
        x: left + width / 2,
        y: top + height / 2,
      };
    },
    inflateRect(rect, padding = 0) {
      return {
        left: rect.left - padding,
        top: rect.top - padding,
        right: rect.right + padding,
        bottom: rect.bottom + padding,
        width: rect.width + padding * 2,
        height: rect.height + padding * 2,
        x: rect.left + rect.width / 2,
        y: rect.top + rect.height / 2,
      };
    },
    overlapArea(a, b) {
      if (!a || !b) return 0;
      const width = Math.max(0, Math.min(a.right, b.right) - Math.max(a.left, b.left));
      const height = Math.max(0, Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top));
      return width * height;
    },
    previewObstacleRects(isMobile, vw, vh, padding = 12) {
      return this.estimatedPanelRects(isMobile, vw, vh, padding);
    },
    estimatedPanelRects(isMobile, vw, vh, padding = 12) {
      if (isMobile) {
        const height = this.clamp(vh * 0.44, 250, 360);
        return [this.inflateRect(this.rectFromBounds(0, vh - height, vw, height), padding)];
      }
      const rem = 16;
      const leftX = this.clamp(vw * 0.038, 1.2 * rem, 3.8 * rem);
      const leftW = this.clamp(vw * 0.16, 13.5 * rem, 18 * rem);
      const leftH = 300;
      const leftTop = vh * 0.44 - leftH * 0.35;
      const rightGap = this.clamp(vw * 0.04, 1.2 * rem, 4 * rem);
      const rightW = this.clamp(vw * 0.22, 19 * rem, 25 * rem);
      const rightX = vw - rightGap - rightW;
      const topTop = this.clamp(vh * 0.1, 5.6 * rem, 7.2 * rem);
      const middleTop = vh * 0.42;
      const bottomGap = this.clamp(vh * 0.06, 2 * rem, 4.4 * rem);
      const bottomH = 180;
      return [
        this.rectFromBounds(leftX, leftTop, leftW, leftH),
        this.rectFromBounds(rightX, topTop, rightW, 112),
        this.rectFromBounds(rightX, middleTop, rightW, 176),
        this.rectFromBounds(rightX, vh - bottomGap - bottomH, rightW, bottomH),
      ].map((rect) => this.inflateRect(rect, padding));
    },
    hoverPreviewPositionCandidates(anchor, width, height, offset, isMobile, vw, vh, margin) {
      const aboveTop = anchor.top - height - offset;
      const sideTop = anchor.y - height / 2;
      const belowTop = anchor.bottom + offset;
      const centerLeft = anchor.x - width / 2;
      const candidates = [
        { left: centerLeft, top: aboveTop, rank: 0 },
        { left: anchor.left - width - offset, top: aboveTop, rank: 0.3 },
        { left: anchor.right + offset, top: aboveTop, rank: 0.35 },
      ];
      if (!isMobile) {
        candidates.push(
          { left: anchor.left - width - offset, top: sideTop, rank: 3 },
          { left: anchor.right + offset, top: sideTop, rank: 3.2 },
          { left: vw / 2 - width / 2, top: margin + 72, rank: 8 },
          { left: vw / 2 - width / 2, top: vh / 2 - height / 2, rank: 8.4 },
          { left: vw / 2 - width / 2, top: vh - margin - height, rank: 8.8 }
        );
      }
      candidates.push(
        { left: centerLeft, top: belowTop, rank: 5 },
        { left: anchor.left - width - offset, top: belowTop, rank: 5.25 },
        { left: anchor.right + offset, top: belowTop, rank: 5.35 }
      );
      return candidates;
    },
    setVh() {
      document.documentElement.style.setProperty(
        "--vh",
        `${window.innerHeight * 0.01}px`
      );
    },
    hoverPreviewImageCandidates(payload) {
      const activity = payload.activity || {};
      return hoverImageCandidates(activity, this.theme);
    },
    resolveHoverPreviewImage(payload) {
      return (
        this.hoverPreviewImageCandidates(payload)[0] ||
        activityPlaceholderImage(this.theme)
      );
    },
    isPlaceholderImage(src) {
      return isActivityPlaceholderImage(src);
    },
    activityDateValue(activity) {
      const value = Date.parse(activity && activity.date);
      return Number.isFinite(value) ? value : Number.POSITIVE_INFINITY;
    },
    sortActivities(activities = []) {
      return activities
        .filter(Boolean)
        .slice()
        .sort((a, b) => {
          const dateDiff = this.activityDateValue(a) - this.activityDateValue(b);
          if (dateDiff !== 0) return dateDiff;
          return String(a.title || "").localeCompare(String(b.title || ""), "zh-CN");
        });
    },
    formatDateShort(value) {
      if (!value) return "待定";
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) return "待定";
      return `${date.getMonth() + 1}.${date.getDate()}`;
    },
    formatDateRange(activity = {}) {
      const start = this.formatDateShort(activity.date);
      const end = activity.endDate ? this.formatDateShort(activity.endDate) : "";
      if (!end || end === start) return start;
      return `${start}-${end}`;
    },
    remainingSeats(activity = {}) {
      const capacity = Number(activity.capacity) || 0;
      const enrolled = Number(activity.enrolled) || 0;
      if (!capacity) return null;
      return Math.max(capacity - enrolled, 0);
    },
    quotaLabel(activity = {}) {
      const capacity = Number(activity.capacity) || 0;
      const enrolled = Number(activity.enrolled) || 0;
      if (!capacity) return "名额待定";
      return `${enrolled}/${capacity} 已报名`;
    },
    remainingLabel(activity = {}) {
      const remaining = this.remainingSeats(activity);
      if (remaining == null) return "待定";
      return remaining > 0 ? `余 ${remaining}` : "已满";
    },
    cleanText(value, maxLength = 72) {
      const text = String(value || "")
        .replace(/<[^>]+>/g, "")
        .replace(/\s+/g, " ")
        .trim();
      if (text.length <= maxLength) return text;
      return `${text.slice(0, maxLength - 1)}…`;
    },
    registerFieldLabels(activity = {}) {
      const fields = Array.isArray(activity.registerFields)
        ? activity.registerFields
        : [];
      const labels = fields
        .filter((field) => field && field.label)
        .slice(0, 4)
        .map((field) => `${field.label}${field.required ? "*" : ""}`);
      return labels.length ? labels : ["姓名*", "学号*", "联系方式*"];
    },
    categoryIcon(location = {}) {
      if (location.category === 1) return "book";
      if (location.category === 2) return "leaf";
      return "flag";
    },
    buildHoverDossier(preview) {
      const location = preview.location || {};
      const activity = preview.activity || {};
      const activities = this.sortActivities(
        preview.activities && preview.activities.length
          ? preview.activities
          : [activity]
      );
      const capacityTotal = activities.reduce(
        (sum, item) => sum + (Number(item.capacity) || 0),
        0
      );
      const enrolledTotal = activities.reduce(
        (sum, item) => sum + (Number(item.enrolled) || 0),
        0
      );
      const remainingTotal = capacityTotal
        ? Math.max(capacityTotal - enrolledTotal, 0)
        : "—";
      const schedule = activities.slice(0, 4).map((item) => ({
        id: item.id,
        title: item.title || "未命名活动",
        dateRange: this.formatDateRange(item),
        remainingLabel: this.remainingLabel(item),
        active: item.id === activity.id,
      }));
      const locationMeta = [location.province, location.city]
        .filter((value, index, arr) => value && arr.indexOf(value) === index)
        .join(" · ");

      return {
        key: preview.key,
        locationName: location.name || "实践地点",
        locationMeta,
        locationSummary: this.cleanText(location.summary, 64),
        activityCount: activities.length || preview.activityCount || 1,
        remainingTotal,
        hiddenActivityCount: Math.max(activities.length - schedule.length, 0),
        schedule,
        categoryIcon: this.categoryIcon(location),
        active: {
          dateRange: this.formatDateRange(activity),
          place: activity.place || locationMeta || "地点待定",
          quota: this.quotaLabel(activity),
          fields: this.registerFieldLabels(activity),
          description: this.cleanText(activity.description, 76),
        },
      };
    },
    setHoverPreview(payload) {
      if (!payload || !payload.activity || !payload.location || !payload.screen) {
        this.hoverPreview = null;
        return;
      }
      const key = `${payload.location.id}:${payload.activity.id}`;
      const image = this.resolveHoverPreviewImage(payload);

      this.hoverPreview = {
        key,
        location: payload.location,
        activity: payload.activity,
        activities: this.sortActivities(payload.activities || [payload.activity]),
        hasMoreActivities: payload.hasMoreActivities,
        activityCount: payload.activityCount,
        image,
        focusLabelBox: payload.focusLabelBox,
        x: payload.screen.x,
        y: payload.screen.y,
      };
    },
    onHoverPreviewImageError() {
      if (!this.hoverPreview || !this.hoverPreview.image) return;
      if (isActivityPlaceholderImage(this.hoverPreview.image)) return;
      this.hoverPreview = {
        ...this.hoverPreview,
        image: activityPlaceholderImage(this.theme),
      };
    },
    beforeMapDossierEnter(el) {
      const glass = el.querySelectorAll(".map-info-panel__glass");
      const panelContent = el.querySelectorAll(".map-info-panel > *:not(.map-info-panel__glass)");
      gsap.set(el, { opacity: 1, force3D: true });
      gsap.set(glass, { opacity: 0, force3D: true });
      gsap.set(panelContent, {
        opacity: 0,
        filter: "blur(8px)",
        force3D: true,
      });
      gsap.set(el.querySelector(".map-info-panel--left"), {
        transform: "translate3d(0, 10px, 0) translateY(-35%) scale(0.96)",
        force3D: true,
      });
      gsap.set(
        el.querySelectorAll(".map-info-panel--top, .map-info-panel--middle, .map-info-panel--bottom"),
        {
          transform: "translate3d(0, 10px, 0) scale(0.96)",
          force3D: true,
        }
      );
    },
    enterMapDossier(el, done) {
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          const tl = gsap.timeline({ onComplete: done });
          tl.to(
            el,
            {
              opacity: 1,
              duration: 0.34,
              ease: "power3.out",
            },
            0
          )
            .to(
              el.querySelectorAll(".map-info-panel__glass"),
              {
                opacity: 1,
                duration: 0.34,
                ease: "power3.out",
              },
              0
            )
            .to(
              el.querySelectorAll(".map-info-panel > *:not(.map-info-panel__glass)"),
              {
                opacity: 1,
                filter: "blur(0px)",
                duration: 0.34,
                ease: "power3.out",
              },
              0
            )
            .to(
              el.querySelector(".map-info-panel--left"),
              {
                transform: "translate3d(0, 0, 0) translateY(-35%) scale(1)",
                duration: 0.34,
                ease: "power3.out",
              },
              0
            )
            .to(
              el.querySelectorAll(".map-info-panel--top, .map-info-panel--middle, .map-info-panel--bottom"),
              {
                transform: "translate3d(0, 0, 0) scale(1)",
                duration: 0.34,
                ease: "power3.out",
              },
              0
            );
        });
      });
    },
    leaveMapDossier(el, done) {
      const tl = gsap.timeline({ onComplete: done });
      tl.to(
        el,
        {
          opacity: 0,
          duration: 0.28,
          ease: "power2.out",
        },
        0
      )
        .to(
          el.querySelectorAll(".map-info-panel__glass"),
          {
            opacity: 0,
            duration: 0.28,
            ease: "power2.out",
          },
          0
        )
        .to(
          el.querySelectorAll(".map-info-panel > *:not(.map-info-panel__glass)"),
          {
            opacity: 0,
            filter: "blur(8px)",
            duration: 0.28,
            ease: "power2.out",
          },
          0
        )
        .to(
          el.querySelector(".map-info-panel--left"),
          {
            transform: "translate3d(0, 10px, 0) translateY(-35%) scale(0.96)",
            duration: 0.28,
            ease: "power2.out",
          },
          0
        )
        .to(
          el.querySelectorAll(".map-info-panel--top, .map-info-panel--middle, .map-info-panel--bottom"),
          {
            transform: "translate3d(0, 10px, 0) scale(0.96)",
            duration: 0.28,
            ease: "power2.out",
          },
          0
        );
    },
    handleEnterMap() {
      if (!this.experience) return;
      this.experience.revealMapContent();
    },
    handleHomeIntroReady() {
      if (!this.experience) return;
      const route = this.$route;
      const mapOnlyHome = route.name === "Home" && route.query && route.query.map === "1";
      if (route.name === "Home" && !mapOnlyHome) {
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
      const mapOnlyHome =
        route.name === "Home" && route.query && route.query.map === "1";
      if (gl && (route.name !== "Home" || mapOnlyHome)) {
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
  background: var(--placeholder);
}
.map-hover-preview__image img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
  transform: scale(1.04);
  transition: transform 0.8s ease;
}
.map-hover-preview__body {
  padding: 0.72rem 0.86rem 0.82rem;
}
.map-hover-preview h2 {
  font-size: 0.96rem;
  line-height: 1.38;
  font-weight: bold;
  letter-spacing: 0;
}

.map-hover-dossier {
  position: fixed;
  inset: 0;
  z-index: 14;
  pointer-events: none;
  color: var(--ink);
}
.map-info-panel {
  position: absolute;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--pencil) 28%, transparent);
  border-radius: 8px;
  background: transparent;
  color: var(--ink);
  transform: translateZ(0);
  backface-visibility: hidden;
}
.map-info-panel__glass {
  position: absolute;
  inset: 0;
  z-index: 0;
  border-radius: inherit;
  pointer-events: none;
  background: color-mix(in srgb, var(--surface) 18%, transparent);
  box-shadow:
    0 1.2rem 2.8rem color-mix(in srgb, var(--shadow) 76%, transparent),
    inset 0 1px 0 rgba(255, 255, 255, 0.24);
  opacity: 1;
  backdrop-filter: blur(var(--map-panel-blur)) saturate(1.18);
  -webkit-backdrop-filter: blur(var(--map-panel-blur)) saturate(1.18);
  transform: translateZ(0);
  backface-visibility: hidden;
}
:root[data-theme="dark"] .map-info-panel {
  border-color: color-mix(in srgb, var(--pencil) 34%, transparent);
}
:root[data-theme="dark"] .map-info-panel__glass {
  background: color-mix(in srgb, var(--surface) 16%, transparent);
  box-shadow:
    0 1.2rem 3.2rem rgba(0, 0, 0, 0.46),
    inset 0 1px 0 rgba(255, 255, 255, 0.08);
}
.map-info-panel > *:not(.map-info-panel__glass) {
  position: relative;
  z-index: 1;
}
.map-info-panel--left {
  left: clamp(1.2rem, 3.8vw, 3.8rem);
  top: 44%;
  width: clamp(13.5rem, 16vw, 18rem);
  min-height: 18.6rem;
  padding: 1rem 1.05rem 1.1rem;
  transform: translateY(-35%);
}
.map-info-panel--top {
  right: clamp(1.2rem, 4vw, 4rem);
  top: clamp(5.6rem, 10vh, 7.2rem);
  width: clamp(19rem, 22vw, 25rem);
  padding: 1rem 1.05rem 1.05rem;
}
.map-info-panel--middle {
  right: clamp(1.2rem, 4vw, 4rem);
  top: 42%;
  width: clamp(19rem, 22vw, 25rem);
  padding: 1rem 1.05rem 1.05rem;
}
.map-info-panel--bottom {
  right: clamp(1.2rem, 4vw, 4rem);
  bottom: clamp(2rem, 6vh, 4.4rem);
  width: clamp(19rem, 22vw, 25rem);
  min-height: 10.4rem;
  padding: 1rem 1.05rem 1.05rem;
}
.map-info-panel__header {
  display: flex;
  align-items: center;
  gap: 0.42rem;
  margin-bottom: 0.72rem;
  color: var(--pencil);
  font-size: 0.76rem;
  line-height: 1;
  font-weight: 700;
  letter-spacing: 0.08em;
}
.map-info-panel__header .base-icon {
  flex: 0 0 auto;
}
.map-info-panel--left .map-info-panel__header {
  font-weight: 500;
  letter-spacing: 0.06em;
}
.map-info-panel h3 {
  margin: 0;
  font-family: "AaLaoFuZi", "ShipleyRegular", "SabonLTStd", serif;
  font-size: clamp(2rem, 2.4vw, 3rem);
  line-height: 1.05;
  font-weight: 400;
  letter-spacing: 0;
}
.map-info-panel--left h3 {
  font-family: "DunHuangFeiTianXingKai", "Songti SC", serif;
  font-weight: 400;
}
.map-info-panel__meta {
  margin-top: 0.35rem;
  font-size: 0.82rem;
  line-height: 1.45;
  color: color-mix(in srgb, var(--ink) 68%, transparent);
}
.map-info-panel__summary {
  margin-top: 0.82rem;
  font-size: 0.86rem;
  line-height: 1.62;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
  overflow: hidden;
}
.map-info-stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.58rem;
  margin-top: 0.9rem;
}
.map-info-stats span {
  min-width: 0;
  padding: 0.6rem 0.64rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 18%, transparent);
  border-radius: 7px;
  font-size: 0.74rem;
  line-height: 1.2;
  color: color-mix(in srgb, var(--ink) 76%, transparent);
}
.map-info-stats strong {
  display: block;
  margin-bottom: 0.12rem;
  font-size: 1.08rem;
  line-height: 1;
  color: var(--ink);
}
.map-schedule-list {
  list-style: none;
  display: grid;
  gap: 0.56rem;
}
.map-schedule-list li {
  display: grid;
  grid-template-columns: 4.7rem minmax(0, 1fr) auto;
  align-items: center;
  gap: 0.62rem;
  min-height: 2.3rem;
  padding: 0.46rem 0.56rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 14%, transparent);
  border-radius: 7px;
}
.map-schedule-list li.active {
  border-color: color-mix(in srgb, var(--pencil) 42%, transparent);
}
.map-schedule-list__date {
  font-variant-numeric: tabular-nums;
  font-size: 0.78rem;
  color: var(--pencil);
  white-space: nowrap;
}
.map-schedule-list strong {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 0.84rem;
  line-height: 1.25;
}
.map-schedule-list em {
  font-style: normal;
  font-size: 0.74rem;
  color: color-mix(in srgb, var(--ink) 62%, transparent);
  white-space: nowrap;
}
.map-info-panel__note {
  margin-top: 0.58rem;
  font-size: 0.76rem;
  color: color-mix(in srgb, var(--ink) 62%, transparent);
}
.map-detail-list {
  display: grid;
  gap: 0.62rem;
}
.map-detail-list div {
  display: grid;
  grid-template-columns: 3.2rem minmax(0, 1fr);
  gap: 0.7rem;
  align-items: baseline;
}
.map-detail-list dt {
  font-size: 0.76rem;
  color: color-mix(in srgb, var(--ink) 58%, transparent);
}
.map-detail-list dd {
  min-width: 0;
  margin: 0;
  font-size: 0.9rem;
  line-height: 1.48;
  color: var(--ink);
}
.map-field-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.46rem;
}
.map-field-chips span {
  max-width: 100%;
  padding: 0.38rem 0.58rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 18%, transparent);
  border-radius: 999px;
  font-size: 0.76rem;
  line-height: 1.2;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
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
  .map-hover-dossier {
    top: auto;
    bottom: 0;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 0.62rem;
    align-content: end;
    padding: 0 0.9rem calc(0.9rem + env(safe-area-inset-bottom));
  }
  .map-info-panel,
  .map-info-panel--left,
  .map-info-panel--top,
  .map-info-panel--middle,
  .map-info-panel--bottom {
    position: relative;
    inset: auto;
    width: auto;
    min-height: 0;
    padding: 0.74rem 0.78rem;
    transform: none;
  }
  .map-info-panel--left {
    grid-column: 1 / -1;
  }
  .map-info-panel h3 {
    font-size: 1.7rem;
  }
  .map-info-panel__header {
    margin-bottom: 0.48rem;
    font-size: 0.68rem;
  }
  .map-info-panel__meta,
  .map-info-panel__summary,
  .map-detail-list dd {
    font-size: 0.76rem;
  }
  .map-info-panel__summary {
    margin-top: 0.5rem;
    -webkit-line-clamp: 2;
  }
  .map-info-stats {
    margin-top: 0.56rem;
  }
  .map-info-stats span {
    padding: 0.42rem 0.5rem;
    font-size: 0.68rem;
  }
  .map-schedule-list {
    gap: 0.4rem;
  }
  .map-schedule-list li {
    grid-template-columns: 3.25rem minmax(0, 1fr);
    gap: 0.4rem;
    min-height: 2rem;
    padding: 0.38rem 0.44rem;
  }
  .map-schedule-list em {
    display: none;
  }
  .map-schedule-list__date,
  .map-schedule-list strong,
  .map-detail-list dt,
  .map-field-chips span {
    font-size: 0.68rem;
  }
  .map-detail-list {
    gap: 0.44rem;
  }
  .map-detail-list div {
    grid-template-columns: 2.4rem minmax(0, 1fr);
    gap: 0.42rem;
  }
  .map-field-chips {
    gap: 0.32rem;
  }
  .map-field-chips span {
    padding: 0.3rem 0.42rem;
  }
  .map-hover-preview__image {
    height: 7.2rem;
  }
  .map-hover-preview__body {
    padding: 0.72rem 0.8rem 0.78rem;
  }
  .map-hover-preview h2 {
    font-size: 0.94rem;
  }
}

@media (min-width: 48.01rem) and (max-width: 72rem) {
  .map-info-panel--left {
    left: 1.2rem;
    width: 13rem;
  }
  .map-info-panel--top,
  .map-info-panel--middle,
  .map-info-panel--bottom {
    right: 1.2rem;
    width: 18rem;
  }
  .map-schedule-list li {
    grid-template-columns: 3.9rem minmax(0, 1fr);
  }
  .map-schedule-list em {
    display: none;
  }
}
</style>
