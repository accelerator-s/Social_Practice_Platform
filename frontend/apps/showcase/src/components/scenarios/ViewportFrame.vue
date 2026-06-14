<!-- 视口预演框：把内容约束在指定宽度里，模拟不同屏幕宽度下的布局。
     仅本地 showcase 调试用，宽度档位写死（360/390/768/1024/1440 与自适应）。 -->
<template>
  <div class="vp">
    <div class="vp__bar">
      <span class="vp__label">视口宽度</span>
      <div class="vp__widths">
        <button
          v-for="w in widths"
          :key="w"
          class="vp__chip"
          :class="{ 'is-active': w === active }"
          type="button"
          @click="active = w"
        >
          {{ w === 0 ? '自适应' : w + 'px' }}
        </button>
      </div>
    </div>
    <div class="vp__stage">
      <div class="vp__screen" :style="screenStyle">
        <slot />
      </div>
    </div>
  </div>
</template>

<script>
const WIDTHS = [0, 360, 390, 768, 1024, 1440];

export default {
  name: "ViewportFrame",
  data() {
    return { widths: WIDTHS, active: 0 };
  },
  computed: {
    screenStyle() {
      if (!this.active) return { width: "100%" };
      return { width: this.active + "px", maxWidth: "100%" };
    },
  },
};
</script>

<style scoped>
.vp {
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
  background: color-mix(in srgb, var(--surface) 70%, transparent);
}
.vp__bar {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  flex-wrap: wrap;
  padding: 0.7rem 1rem;
  border-bottom: 1px solid var(--border);
}
.vp__label {
  font-size: 0.78rem;
  letter-spacing: 0.1em;
  opacity: 0.6;
}
.vp__widths {
  display: flex;
  gap: 0.4rem;
  flex-wrap: wrap;
}
.vp__chip {
  padding: 0.3rem 0.7rem;
  font-size: 0.78rem;
  color: var(--ink);
  background: transparent;
  border: 1px solid var(--border);
  border-radius: 999px;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s;
}
.vp__chip:hover {
  color: var(--pencil);
  border-color: var(--pencil);
}
.vp__chip.is-active {
  color: var(--on-accent);
  background: var(--pencil);
  border-color: var(--pencil);
}
.vp__chip:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}
.vp__stage {
  display: flex;
  justify-content: center;
  padding: 1.4rem;
  overflow-x: auto;
}
.vp__screen {
  transition: width 0.25s ease;
}
</style>
