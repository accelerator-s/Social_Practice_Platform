<!-- 按钮 —— 合并现有 4 种事实变体：
       solid    实心主按钮（ActivityForm.submit：pencil 底 + on-accent 字）
       outline  轮廓次按钮（ProjectDetail.cta：pencil 描边，hover 反白）
       pill      胶囊 CTA（Home.enter-cta：圆角 999 + 上浮投影）
       icon      图标按钮（AppMenu.icon-btn：44x44 透明，hover 淡底）
     loading 时显示「…」并禁用。文案由 slot 传入；图标用 icon slot 或默认 slot。 -->
<template>
  <button
    class="base-btn"
    :class="[`base-btn--${variant}`, `base-btn--${size}`, { 'is-block': block, 'is-loading': loading }]"
    :type="type"
    :disabled="disabled || loading"
    @click="$emit('click', $event)"
  >
    <span v-if="loading" class="base-btn__dots" aria-hidden="true">…</span>
    <slot v-else />
  </button>
</template>

<script>
export default {
  name: "BaseButton",
  props: {
    variant: {
      type: String,
      default: "solid",
      validator: (v) => ["solid", "outline", "pill", "icon"].includes(v),
    },
    size: {
      type: String,
      default: "md",
      validator: (v) => ["sm", "md"].includes(v),
    },
    type: { type: String, default: "button" },
    disabled: { type: Boolean, default: false },
    loading: { type: Boolean, default: false },
    block: { type: Boolean, default: false },
  },
};
</script>

<style scoped>
.base-btn {
  font-family: inherit;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  border-radius: 3px;
  letter-spacing: 0.1em;
  border: 1px solid transparent;
}
.base-btn:disabled {
  cursor: default;
  opacity: 0.6;
}
.base-btn.is-block {
  width: 100%;
}

/* size */
.base-btn--md {
  padding: 0.7rem 1.4rem;
  font-size: 0.95rem;
}
.base-btn--sm {
  padding: 0.45rem 0.95rem;
  font-size: 0.85rem;
}

/* solid 实心主按钮（来源 ActivityForm.submit） */
.base-btn--solid {
  background: var(--pencil);
  color: var(--on-accent);
  border-color: var(--pencil);
}
.base-btn--solid.base-btn--md {
  padding-block: 0.55rem;
}
.base-btn--solid.base-btn--sm {
  padding-block: 0.34rem;
}
.base-btn--solid:not(:disabled):hover {
  opacity: 0.9;
}

/* outline 轮廓次按钮（来源 ProjectDetail.cta） */
.base-btn--outline {
  background: transparent;
  border-color: var(--pencil);
  color: var(--pencil);
  transition: background 0.2s, color 0.2s;
}
.base-btn--outline:not(:disabled):hover {
  background: var(--pencil);
  color: var(--on-accent);
}

/* pill 胶囊 CTA（来源 Home.enter-cta） */
.base-btn--pill {
  border-radius: 999px;
  padding: 0.76rem 2.35rem;
  border-color: var(--pencil);
  background: color-mix(in srgb, var(--surface) 72%, transparent);
  color: var(--pencil);
  letter-spacing: 0.16em;
  font-size: 0.92rem;
  white-space: nowrap;
  transition: background 0.24s, color 0.24s, transform 0.24s, box-shadow 0.24s;
}
.base-btn--pill:not(:disabled):hover {
  background: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-2px);
  box-shadow: 0 0.8rem 2rem var(--shadow);
}

/* icon 图标按钮（来源 AppMenu.icon-btn） */
.base-btn--icon {
  width: 44px;
  height: 44px;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--ink);
  opacity: 0.8;
  border-radius: 6px;
  transition: opacity 0.2s, background 0.2s;
}
.base-btn--icon:not(:disabled):hover {
  opacity: 1;
  background: var(--border);
}

.base-btn:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}

@media (prefers-reduced-motion: reduce) {
  .base-btn--pill {
    transition: background 0.24s, color 0.24s;
  }
  .base-btn--pill:not(:disabled):hover {
    transform: none;
  }
}
</style>
