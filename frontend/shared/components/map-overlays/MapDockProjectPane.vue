<!-- 停靠面板的选中项目详情：封面 + 标题 + 一句简介 + 该地点的全部活动+ 出口按钮。 -->
<template>
  <transition name="dock-pane" mode="out-in">
    <article :key="selected.id" class="map-dock-pane">
      <div
        v-if="coverVisible"
        class="map-dock-pane__cover"
        :class="{ 'is-placeholder': isPlaceholder(selected.cover) }"
      >
        <img
          :src="selected.cover"
          :alt="$t('common.map.previewAlt', { name: selected.name })"
          @error="coverFailed = true"
        />
      </div>
      <h4 class="map-dock-pane__name">{{ selected.name }}</h4>
      <p v-if="selected.summary" class="map-dock-pane__summary">
        {{ selected.summary }}
      </p>
      <ul v-if="selected.activities.length" class="map-dock-pane__activities">
        <li v-for="activity in selected.activities" :key="activity.id">
          <button type="button" class="map-dock-pane__activity" @click="$emit('open-apply', { projectId: selected.id, activityId: activity.id })">
          <span class="map-dock-pane__date">{{ activity.dateRange }}</span>
          <strong>{{ activity.title }}</strong>
          <em>{{ activity.quotaLabel }}</em>
          </button>
        </li>
      </ul>
      <p v-else class="map-dock-pane__empty">
        {{ $t("common.map.noActivities") }}
      </p>
      <div class="map-dock-pane__actions">
        <button
          type="button"
          class="map-dock-pane__action"
          @click="$emit('open-project', selected.id)"
        >
          {{ $t("common.map.viewProject") }}
        </button>
        <button
          v-if="selected.hasRegistration"
          type="button"
          class="map-dock-pane__action map-dock-pane__action--primary"
          @click="$emit('open-apply', { projectId: selected.id })"
        >
          {{ $t("common.map.applyActivity") }}
        </button>
      </div>
    </article>
  </transition>
</template>

<script>
import { isActivityPlaceholder } from "../../data/media.js";

export default {
  name: "MapDockProjectPane",
  props: {
    selected: {
      type: Object,
      required: true,
    },
  },
  data() {
    return {
      coverFailed: false,
    };
  },
  computed: {
    coverVisible() {
      return !!this.selected.cover && !this.coverFailed;
    },
  },
  watch: {
    "selected.id"() {
      this.coverFailed = false;
    },
  },
  methods: {
    isPlaceholder(src) {
      return isActivityPlaceholder(src);
    },
  },
};
</script>

<style>
.map-dock-pane {
  display: grid;
  gap: 0.6rem;
}
.map-dock-pane__cover {
  overflow: hidden;
  border-radius: 7px;
  background: var(--placeholder);
}
/* 封面比例不固定，按原比例完整展示，超高时留白不裁剪 */
.map-dock-pane__cover img {
  width: 100%;
  height: auto;
  max-height: 12rem;
  display: block;
  object-fit: contain;
}
.map-dock-pane__name {
  margin: 0;
  font-size: 1.05rem;
  line-height: 1.4;
  font-weight: 700;
}
.map-dock-pane__summary {
  margin: 0;
  font-size: 0.84rem;
  line-height: 1.6;
  color: color-mix(in srgb, var(--ink) 76%, transparent);
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
  overflow: hidden;
}
.map-dock-pane__activities {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 0.5rem;
  max-height: 16rem;
  overflow-y: auto;
  padding: 0.2rem;
}
.map-dock-pane__activity {
  width: 100%;
  text-align: left;
  font: inherit;
  color: inherit;
  background: var(--surface);
  cursor: pointer;
  display: grid;
  grid-template-columns: 4.2rem minmax(0, 1fr) auto;
  align-items: center;
  gap: 0.55rem;
  padding: 0.44rem 0.56rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 14%, transparent);
  border-radius: 7px;
}
.map-dock-pane__date {
  font-variant-numeric: tabular-nums;
  font-size: 0.76rem;
  color: var(--pencil);
  white-space: nowrap;
}
.map-dock-pane__activities strong {
  min-width: 0;
  white-space: normal;
  overflow-wrap: anywhere;
  font-size: 0.82rem;
  line-height: 1.3;
}
.map-dock-pane__activities em {
  font-style: normal;
  font-size: 0.72rem;
  color: color-mix(in srgb, var(--ink) 60%, transparent);
  white-space: nowrap;
}
.map-dock-pane__empty {
  margin: 0;
  font-size: 0.76rem;
  color: color-mix(in srgb, var(--ink) 60%, transparent);
}
.map-dock-pane__actions {
  display: flex;
  gap: 0.55rem;
  margin-top: 0.15rem;
}
.map-dock-pane__action {
  flex: 1 1 auto;
  padding: 0.5rem 0.7rem;
  border: 1px solid var(--pencil);
  border-radius: 7px;
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 0.84rem;
  cursor: pointer;
  transition: opacity 0.2s, transform 0.2s, background-color 0.2s;
}
.map-dock-pane__action:hover {
  transform: translateY(-1px);
}
.map-dock-pane__action--primary {
  background: var(--pencil);
  color: var(--on-accent);
}
.map-dock-pane__action--primary:hover {
  opacity: 0.88;
}
.dock-pane-enter-active,
.dock-pane-leave-active {
  transition: opacity 0.2s ease, transform 0.24s ease;
}
.dock-pane-enter,
.dock-pane-leave-to {
  opacity: 0;
  transform: translate3d(0, 8px, 0);
}

@media (max-width: 48rem) {
  .map-dock-pane__cover img {
    max-height: 9rem;
  }
}
.map-dock-pane__activity:focus-visible { outline: 2px solid var(--pencil); outline-offset: 1px; }
@media (max-width: 24rem) { .map-dock-pane__activity { grid-template-columns: 1fr; } }
</style>
