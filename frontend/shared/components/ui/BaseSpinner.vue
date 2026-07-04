<!-- 加载旋转环 —— 纯 CSS keyframes，色用 var(--pencil)。新增组件（现无）。
     prefers-reduced-motion 下停转、改静态环。 -->
<template>
  <span
    class="base-spinner"
    :style="{ width: px, height: px }"
    role="status"
    :aria-label="$t('common.loading')"
  ></span>
</template>

<script>
export default {
  name: "BaseSpinner",
  props: {
    size: { type: [Number, String], default: 24 },
  },
  computed: {
    px() {
      return typeof this.size === "number" ? `${this.size}px` : this.size;
    },
  },
};
</script>

<style scoped>
.base-spinner {
  display: inline-block;
  border: 2px solid color-mix(in srgb, var(--pencil) 24%, transparent);
  border-top-color: var(--pencil);
  border-radius: 999px;
  animation: base-spinner-rotate 0.8s linear infinite;
}
@keyframes base-spinner-rotate {
  to {
    transform: rotate(360deg);
  }
}
@media (prefers-reduced-motion: reduce) {
  .base-spinner {
    animation: none;
  }
}
</style>
