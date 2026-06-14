<!-- auto-fill 响应式网格 —— 统一现有 2 处列表网格（library/results）。
     用法：<BaseGrid :min="'16rem'" :gap="'1.6rem'" max-width="60rem">…</BaseGrid>
     视觉基线来自 ProjectLibrary.vue:69-75。 -->
<template>
  <div class="base-grid" :style="gridStyle">
    <slot />
  </div>
</template>

<script>
export default {
  name: "BaseGrid",
  props: {
    // 每列最小宽度（auto-fill 断点）。
    min: { type: String, default: "16rem" },
    gap: { type: String, default: "1.6rem" },
    // 可选最大宽度并居中（内容页常用 60rem）。
    maxWidth: { type: String, default: "" },
  },
  computed: {
    gridStyle() {
      const s = {
        gap: this.gap,
        gridTemplateColumns: `repeat(auto-fill, minmax(${this.min}, 1fr))`,
      };
      if (this.maxWidth) {
        s.maxWidth = this.maxWidth;
        s.margin = "0 auto";
      }
      return s;
    },
  },
};
</script>

<style scoped>
.base-grid {
  display: grid;
}
</style>
