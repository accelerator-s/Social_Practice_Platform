<!-- 点击针后的停靠面板：桌面停靠右侧、移动端底部抽屉。
     地点头部（城市 + N项目·M活动）+ 多项目列表 + 选中项目详情。 -->
<template>
  <transition
    name="map-dock"
    @before-enter="beforeEnter"
    @enter="enter"
    @leave="leave"
  >
    <section v-if="dock" :key="dock.key" class="map-dock">
      <span class="map-dock__glass" aria-hidden="true"></span>
      <header class="map-dock__header">
        <div class="map-dock__title">
          <h3>{{ dock.point.city || dock.point.mapLabel }}</h3>
          <p>
            {{
              $t("common.map.pointSummary", {
                projects: dock.point.projectCount,
                activities: dock.point.activityCount,
              })
            }}
          </p>
        </div>
        <button
          type="button"
          class="map-dock__close"
          :aria-label="$t('common.map.closePanel')"
          @click="$emit('close')"
        >
          <BaseIcon name="close" :size="16" />
        </button>
      </header>
      <p v-if="dock.point.address" class="map-dock__address">
        {{ dock.point.address }}
      </p>
      <div class="map-dock__content">
        <MapDockProjectList
          v-if="dock.projects.length > 1"
          :projects="dock.projects"
          @select-project="$emit('select-project', $event)"
        />
        <MapDockProjectPane
          v-if="dock.selected"
          :selected="dock.selected"
          @open-project="$emit('open-project', $event)"
          @open-apply="$emit('open-apply', $event)"
        />
      </div>
    </section>
  </transition>
</template>

<script>
import gsap from "gsap";

import BaseIcon from "../ui/BaseIcon.vue";
import MapDockProjectList from "./MapDockProjectList.vue";
import MapDockProjectPane from "./MapDockProjectPane.vue";

export default {
  name: "MapDockPanel",
  components: { BaseIcon, MapDockProjectList, MapDockProjectPane },
  props: {
    dock: {
      type: Object,
      default: null,
    },
  },
  methods: {
    _contentNodes(el) {
      return el.querySelectorAll(
        ".map-dock > *:not(.map-dock__glass)"
      );
    },
    beforeEnter(el) {
      gsap.set(el, {
        opacity: 0,
        transform: "translate3d(18px, 0, 0) scale(0.98)",
        force3D: true,
      });
      gsap.set(el.querySelector(".map-dock__glass"), { opacity: 0 });
      gsap.set(this._contentNodes(el), { opacity: 0, filter: "blur(8px)" });
    },
    enter(el, done) {
      // 双 rAF：等布局与 backdrop-filter 就绪后再播放，避免首帧闪烁。
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          const tl = gsap.timeline({ onComplete: done });
          tl.to(
            el,
            {
              opacity: 1,
              transform: "translate3d(0, 0, 0) scale(1)",
              duration: 0.34,
              ease: "power3.out",
            },
            0
          )
            .to(
              el.querySelector(".map-dock__glass"),
              { opacity: 1, duration: 0.34, ease: "power3.out" },
              0
            )
            .to(
              this._contentNodes(el),
              {
                opacity: 1,
                filter: "blur(0px)",
                duration: 0.34,
                ease: "power3.out",
                stagger: 0.05,
              },
              0.05
            );
        });
      });
    },
    leave(el, done) {
      const tl = gsap.timeline({ onComplete: done });
      tl.to(
        el,
        {
          opacity: 0,
          transform: "translate3d(18px, 0, 0) scale(0.98)",
          duration: 0.28,
          ease: "power2.out",
        },
        0
      ).to(
        this._contentNodes(el),
        { opacity: 0, filter: "blur(8px)", duration: 0.28, ease: "power2.out" },
        0
      );
    },
  },
};
</script>

<style>
.map-dock {
  position: fixed;
  top: clamp(4.9rem, 8vh, 6rem);
  right: 1rem;
  bottom: clamp(1.2rem, 4vh, 2.4rem);
  z-index: 14;
  display: flex;
  flex-direction: column;
  width: 22rem;
  max-width: calc(100vw - 2rem);
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--pencil) 28%, transparent);
  border-radius: 10px;
  background: transparent;
  color: var(--ink);
  transform: translateZ(0);
  backface-visibility: hidden;
  pointer-events: auto;
}
.map-dock__glass {
  position: absolute;
  inset: 0;
  z-index: 0;
  border-radius: inherit;
  pointer-events: none;
  background: color-mix(in srgb, var(--surface) 18%, transparent);
  box-shadow:
    0 1.2rem 2.8rem color-mix(in srgb, var(--shadow) 76%, transparent),
    inset 0 1px 0 rgba(255, 255, 255, 0.24);
  backdrop-filter: blur(var(--map-panel-blur)) saturate(1.18);
  -webkit-backdrop-filter: blur(var(--map-panel-blur)) saturate(1.18);
  transform: translateZ(0);
  backface-visibility: hidden;
}
:root[data-theme="dark"] .map-dock {
  border-color: color-mix(in srgb, var(--pencil) 34%, transparent);
}
:root[data-theme="dark"] .map-dock__glass {
  background: color-mix(in srgb, var(--surface) 16%, transparent);
  box-shadow:
    0 1.2rem 3.2rem rgba(0, 0, 0, 0.46),
    inset 0 1px 0 rgba(255, 255, 255, 0.08);
}
.map-dock > *:not(.map-dock__glass) {
  position: relative;
  z-index: 1;
}
.map-dock__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.8rem;
  padding: 1rem 1.05rem 0;
}
.map-dock__title h3 {
  margin: 0;
  font-family: "DunHuangFeiTianXingKai", "Songti SC", serif;
  font-size: 1.9rem;
  line-height: 1.1;
  font-weight: 400;
  letter-spacing: 0;
}
.map-dock__title p {
  margin: 0.32rem 0 0;
  font-size: 0.8rem;
  line-height: 1.4;
  color: color-mix(in srgb, var(--ink) 66%, transparent);
}
.map-dock__close {
  flex: 0 0 auto;
  display: grid;
  place-items: center;
  width: 2rem;
  height: 2rem;
  padding: 0;
  border: 1px solid color-mix(in srgb, var(--pencil) 24%, transparent);
  border-radius: 50%;
  background: transparent;
  color: var(--ink);
  cursor: pointer;
  transition: border-color 0.2s, transform 0.2s;
}
.map-dock__close:hover {
  border-color: var(--pencil);
  transform: rotate(90deg);
}
.map-dock__address {
  margin: 0.4rem 0 0;
  padding: 0 1.05rem;
  font-size: 0.76rem;
  line-height: 1.5;
  color: color-mix(in srgb, var(--ink) 56%, transparent);
}
.map-dock__content {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding: 0.85rem 1.05rem 1.05rem;
  display: grid;
  gap: 0.85rem;
  align-content: start;
}

@media (max-width: 48rem) {
  .map-dock {
    top: auto;
    right: 0;
    bottom: 0;
    left: 0;
    width: auto;
    max-width: none;
    max-height: min(50vh, 380px);
    border-radius: 14px 14px 0 0;
    border-bottom: none;
    padding-bottom: env(safe-area-inset-bottom);
  }
  .map-dock__header {
    padding: 0.85rem 0.95rem 0;
  }
  .map-dock__title h3 {
    font-size: 1.5rem;
  }
  .map-dock__content {
    padding: 0.7rem 0.95rem 0.95rem;
  }
}
</style>
