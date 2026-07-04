<template>
  <transition
    name="map-dossier"
    @before-enter="beforeEnter"
    @enter="enter"
    @leave="leave"
  >
    <div v-if="dossier" :key="dossier.key" class="map-hover-dossier">
      <aside ref="panelLeft" class="map-info-panel map-info-panel--left">
        <span class="map-info-panel__glass" aria-hidden="true"></span>
        <header class="map-info-panel__header">
          <BaseIcon name="pin" :size="16" />
          <span>{{ $t("common.map.locationOverview") }}</span>
        </header>
        <h3>{{ dossier.locationName }}</h3>
        <p class="map-info-panel__meta">{{ dossier.locationMeta }}</p>
        <div class="map-info-stats">
          <span>
            <strong>{{ dossier.activityCount }}</strong>
            {{ $t("common.map.activities") }}
          </span>
          <span>
            <strong>{{ dossier.remainingTotal }}</strong>
            {{ $t("common.map.remaining") }}
          </span>
        </div>
        <p class="map-info-panel__summary">{{ dossier.locationSummary }}</p>
      </aside>

      <aside ref="panelTop" class="map-info-panel map-info-panel--top">
        <span class="map-info-panel__glass" aria-hidden="true"></span>
        <header class="map-info-panel__header">
          <BaseIcon name="calendar" :size="16" />
          <span>{{ $t("common.map.schedule") }}</span>
        </header>
        <ul class="map-schedule-list">
          <li
            v-for="item in dossier.schedule"
            :key="item.id"
            :class="{ active: item.active }"
          >
            <span class="map-schedule-list__date">{{ item.dateRange }}</span>
            <strong>{{ item.title }}</strong>
            <em>{{ item.remainingLabel }}</em>
          </li>
        </ul>
        <p v-if="dossier.hiddenActivityCount" class="map-info-panel__note">
          {{ $t("common.map.moreActivities", { count: dossier.hiddenActivityCount }) }}
        </p>
      </aside>

      <aside ref="panelMiddle" class="map-info-panel map-info-panel--middle">
        <span class="map-info-panel__glass" aria-hidden="true"></span>
        <header class="map-info-panel__header">
          <BaseIcon :name="dossier.categoryIcon" :size="16" />
          <span>{{ $t("common.map.currentActivity") }}</span>
        </header>
        <dl class="map-detail-list">
          <div>
            <dt>{{ $t("common.map.time") }}</dt>
            <dd>{{ dossier.active.dateRange }}</dd>
          </div>
          <div>
            <dt>{{ $t("common.map.place") }}</dt>
            <dd>{{ dossier.active.place }}</dd>
          </div>
          <div>
            <dt>{{ $t("common.map.quota") }}</dt>
            <dd>{{ dossier.active.quota }}</dd>
          </div>
        </dl>
      </aside>

      <aside ref="panelBottom" class="map-info-panel map-info-panel--bottom">
        <span class="map-info-panel__glass" aria-hidden="true"></span>
        <header class="map-info-panel__header">
          <BaseIcon name="clipboard" :size="16" />
          <span>{{ $t("common.map.enrollment") }}</span>
        </header>
        <div class="map-field-chips">
          <span v-for="field in dossier.active.fields" :key="field">
            {{ field }}
          </span>
        </div>
        <p class="map-info-panel__summary">{{ dossier.active.description }}</p>
      </aside>
    </div>
  </transition>
</template>

<script>
import gsap from "gsap";

import BaseIcon from "../ui/BaseIcon.vue";

export default {
  name: "MapHoverDossier",
  components: { BaseIcon },
  props: {
    dossier: {
      type: Object,
      default: null,
    },
  },
  methods: {
    beforeEnter(el) {
      const glass = el.querySelectorAll(".map-info-panel__glass");
      const panelContent = el.querySelectorAll(
        ".map-info-panel > *:not(.map-info-panel__glass)"
      );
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
        el.querySelectorAll(
          ".map-info-panel--top, .map-info-panel--middle, .map-info-panel--bottom"
        ),
        {
          transform: "translate3d(0, 10px, 0) scale(0.96)",
          force3D: true,
        }
      );
    },
    enter(el, done) {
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
              el.querySelectorAll(
                ".map-info-panel > *:not(.map-info-panel__glass)"
              ),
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
                transform:
                  "translate3d(0, 0, 0) translateY(-35%) scale(1)",
                duration: 0.34,
                ease: "power3.out",
              },
              0
            )
            .to(
              el.querySelectorAll(
                ".map-info-panel--top, .map-info-panel--middle, .map-info-panel--bottom"
              ),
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
    leave(el, done) {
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
          el.querySelectorAll(
            ".map-info-panel--top, .map-info-panel--middle, .map-info-panel--bottom"
          ),
          {
            transform: "translate3d(0, 10px, 0) scale(0.96)",
            duration: 0.28,
            ease: "power2.out",
          },
          0
        );
    },
  },
};
</script>

<style>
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
