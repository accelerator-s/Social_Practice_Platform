<!-- 地图针 hover 极简小卡：单项目 = 缩略图 + 标题 + 城市/活动数；
     多项目 = 城市 + 「N 项目 · M 活动」 + 最多 3 个项目名。 -->
<template>
  <transition name="map-preview">
    <aside
      v-if="preview"
      :key="preview.key"
      class="map-hover-preview"
      :style="previewStyle"
    >
      <template v-if="preview.mode === 'single'">
        <div
          class="map-hover-preview__image"
          :class="{ 'is-placeholder': isPlaceholderImage(preview.image) }"
        >
          <img
            v-if="preview.image"
            :src="preview.image"
            :alt="$t('common.map.previewAlt', { name: preview.title })"
            @error="$emit('image-error')"
          />
        </div>
        <div class="map-hover-preview__body">
          <h2>{{ preview.title }}</h2>
          <p class="map-hover-preview__meta">
            <span v-if="preview.city">{{ preview.city }}</span>
            <span>{{
              $t("common.map.activityCount", { count: preview.activityCount })
            }}</span>
          </p>
        </div>
      </template>
      <template v-else>
        <div class="map-hover-preview__body">
          <h2>{{ preview.city }}</h2>
          <p class="map-hover-preview__meta">
            {{
              $t("common.map.pointSummary", {
                projects: preview.projectCount,
                activities: preview.activityCount,
              })
            }}
          </p>
          <ul class="map-hover-preview__names">
            <li v-for="name in preview.names" :key="name">{{ name }}</li>
          </ul>
          <p v-if="preview.moreCount" class="map-hover-preview__more">
            {{ $t("common.map.moreProjects", { count: preview.moreCount }) }}
          </p>
        </div>
      </template>
    </aside>
  </transition>
</template>

<script>
import { isActivityPlaceholder } from "../../data/media.js";

export default {
  name: "MapHoverPreview",
  props: {
    preview: {
      type: Object,
      default: null,
    },
    previewStyle: {
      type: Object,
      default: () => ({}),
    },
  },
  methods: {
    isPlaceholderImage(src) {
      return isActivityPlaceholder(src);
    },
  },
};
</script>

<style>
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
  overflow: hidden;
  background: var(--placeholder);
}
/* 封面比例不固定，按原比例完整展示，超高时留白不裁剪 */
.map-hover-preview__image img {
  width: 100%;
  height: auto;
  max-height: 8.4rem;
  display: block;
  object-fit: contain;
}
.map-hover-preview__body {
  padding: 0.66rem 0.86rem 0.74rem;
}
.map-hover-preview h2 {
  font-size: 0.96rem;
  line-height: 1.38;
  font-weight: bold;
  letter-spacing: 0;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 1;
  overflow: hidden;
}
.map-hover-preview__meta {
  margin-top: 0.28rem;
  display: flex;
  gap: 0.6rem;
  font-size: 0.76rem;
  line-height: 1.3;
  color: color-mix(in srgb, var(--ink) 64%, transparent);
  white-space: nowrap;
}
.map-hover-preview__names {
  list-style: none;
  margin: 0.42rem 0 0;
  padding: 0;
  display: grid;
  gap: 0.18rem;
}
.map-hover-preview__names li {
  font-size: 0.8rem;
  line-height: 1.42;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.map-hover-preview__names li::before {
  content: "· ";
  color: var(--pencil);
}
.map-hover-preview__more {
  margin-top: 0.3rem;
  font-size: 0.72rem;
  color: color-mix(in srgb, var(--ink) 56%, transparent);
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

@media (max-width: 48rem) {
  .map-hover-preview__image img {
    max-height: 7rem;
  }
  .map-hover-preview__body {
    padding: 0.6rem 0.8rem 0.68rem;
  }
  .map-hover-preview h2 {
    font-size: 0.94rem;
  }
}
</style>
