<!-- 响应式网格；min 指定列的最小宽度，gap 指定列间距，maxWidth 限制容器宽度。 -->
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
        "--grid-gap": this.gap,
        "--grid-min": this.min,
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
  gap: var(--grid-gap);
  grid-template-columns: repeat(auto-fill, minmax(min(100%, var(--grid-min)), 1fr));
}
</style>
