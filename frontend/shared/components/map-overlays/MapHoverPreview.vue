<template>
  <transition name="map-preview">
    <aside
      v-if="preview"
      :key="preview.key"
      class="map-hover-preview"
      :style="previewStyle"
    >
      <div
        class="map-hover-preview__image"
        :class="{ 'is-placeholder': isPlaceholderImage(preview.image) }"
      >
        <img
          v-if="preview.image"
          :src="preview.image"
          :alt="$t('common.map.previewAlt', { name: preview.location.name })"
          @error="$emit('image-error')"
        />
      </div>
      <div class="map-hover-preview__body">
        <h2>{{ preview.activity.title }}</h2>
      </div>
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
</style>
