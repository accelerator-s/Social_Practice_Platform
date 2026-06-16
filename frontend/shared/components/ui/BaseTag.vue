<!-- 标签 / 角标 —— 合并现有三种事实样式：
       surface  分类标签（ProjectCard.category：surface 底 + 2px 圆角）
       solid    类型角标（ResultCard.type：半透明深底恒白字）
       chip     胶囊轮廓（MapHoverDossier chips：pencil 描边胶囊）
     用法：<BaseTag variant="surface" :color="pencilColor">红色教育</BaseTag> -->
<template>
  <span class="base-tag" :class="`base-tag--${variant}`" :style="tagStyle">
    <slot />
  </span>
</template>

<script>
export default {
  name: "BaseTag",
  props: {
    variant: {
      type: String,
      default: "surface",
      validator: (v) => ["surface", "solid", "chip"].includes(v),
    },
    // 仅 surface 变体：覆盖文字色（如 location.pencilColor）。
    color: { type: String, default: "" },
  },
  computed: {
    tagStyle() {
      // surface 变体：分类色作为左侧强调条，文字仍用墨色以保证任何分类色下都清晰可读。
      return this.variant === "surface" && this.color
        ? { borderLeft: `3px solid ${this.color}`, color: this.color }
        : {};
    },
  },
};
</script>

<style scoped>
.base-tag {
  display: inline-block;
  font-size: 0.75rem;
}
/* 分类标签：surface 底、墨字、分类色作左强调条、直角微圆 */
.base-tag--surface {
  background: var(--surface);
  color: var(--ink);
  padding: 0.2rem 0.6rem;
  border-radius: 2px;
}
/* 类型角标：半透明深底恒白字（刻意硬编码，永远暗底） */
.base-tag--solid {
  font-size: 0.7rem;
  letter-spacing: 0.1em;
  background: rgba(43, 43, 43, 0.8);
  color: #fff;
  padding: 0.15rem 0.5rem;
  border-radius: 2px;
}
/* 胶囊轮廓：pencil 淡描边、墨字淡化 */
.base-tag--chip {
  padding: 0.38rem 0.58rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 18%, transparent);
  border-radius: 999px;
  font-size: 0.76rem;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
}
</style>
