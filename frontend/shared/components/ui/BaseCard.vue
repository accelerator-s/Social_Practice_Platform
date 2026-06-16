<!-- 卡片外壳 —— 统一现有 5 处手写卡片公式（surface 玻璃面 + 描边 + 投影 + backdrop blur）。
     用法：<BaseCard interactive>…</BaseCard>；需作链接时 :as="'router-link'" 并透传 to。
     视觉基线来自 ProjectCard.vue:93-107（原样保留，不重设计）。 -->
<template>
  <component
    :is="as"
    class="base-card"
    :class="{ 'is-interactive': interactive, 'is-flush': flush }"
    :style="cardStyle"
    v-bind="$attrs"
  >
    <slot />
  </component>
</template>

<script>
export default {
  name: "BaseCard",
  props: {
    // 渲染元素：'div'（默认）/ 'router-link' / 'a' / 'section' 等。
    as: { type: String, default: "div" },
    // 开启 hover 上浮与加重投影（列表卡用）。
    interactive: { type: Boolean, default: false },
    // 圆角档位：4px 内容卡（默认）/ 3px 列表项 / 8 浮层 / 14 大占位。
    radius: { type: [Number, String], default: 4 },
    // 内边距档位：'none' / 'sm' / 'md' / 'lg'；默认不加内距（由内容自定）。
    pad: { type: String, default: "none" },
    // 去掉内容溢出裁剪（含封面图时需要 overflow:hidden，默认保留）。
    flush: { type: Boolean, default: false },
  },
  computed: {
    cardStyle() {
      const padMap = { none: "0", sm: "0.8rem 1rem", md: "1.2rem", lg: "2.4rem 3rem" };
      return {
        borderRadius: typeof this.radius === "number" ? `${this.radius}px` : this.radius,
        padding: padMap[this.pad] || padMap.none,
      };
    },
  },
};
</script>

<style scoped>
.base-card {
  display: block;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  overflow: hidden;
  box-shadow: 0 1rem 2.4rem color-mix(in srgb, var(--shadow) 70%, transparent);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  color: inherit;
}
.base-card.is-flush {
  overflow: visible;
}
.base-card.is-interactive {
  cursor: pointer;
  transition: transform 0.25s, box-shadow 0.25s;
}
.base-card.is-interactive:hover {
  transform: translateY(-4px);
  box-shadow: 0 10px 30px var(--shadow);
}
@media (prefers-reduced-motion: reduce) {
  .base-card.is-interactive {
    transition: none;
  }
  .base-card.is-interactive:hover {
    transform: none;
  }
}
</style>
