<!-- 按钮有 solid、outline、pill、icon 四种样式。loading 时禁用按钮，文案由默认 slot 传入。
     tone="danger" 把强调绿换成危险色，用于删除、移除、退出这类不可逆操作。
     传 href 时渲染成新窗口打开的链接，避免在 <a> 里再套 <button>。 -->
<template>
  <component
    :is="href ? 'a' : 'button'"
    class="base-btn"
    :class="[`base-btn--${variant}`, `base-btn--${size}`, { 'is-block': block, 'is-loading': loading, 'is-danger': tone === 'danger' }]"
    :type="href ? null : type"
    :disabled="href ? null : disabled || loading"
    :href="href || null"
    :target="href ? '_blank' : null"
    :rel="href ? 'noopener noreferrer' : null"
    @click="$emit('click', $event)"
  >
    <span v-if="loading" class="base-btn__dots" aria-hidden="true">…</span>
    <slot v-else />
  </component>
</template>

<script>
export default {
  name: "BaseButton",
  props: {
    href: { type: String, default: "" },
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
    tone: {
      type: String,
      default: "default",
      validator: (v) => ["default", "danger"].includes(v),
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
  text-decoration: none;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  border-radius: var(--radius-sm);
  letter-spacing: 0.02em;
  border: 1px solid transparent;
  transition: background-color 0.2s, border-color 0.2s, color 0.2s, transform 0.16s ease,
    opacity 0.18s ease;
}
/* 禁用态不用整体透明度压暗（会把文字对比度拖到可读线以下），改为各变体给足对比的灰化配色。 */
.base-btn:disabled {
  cursor: default;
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

/* solid 实心主按钮（来源 ActivityForm.submit）。
   显式 background-color：对比巡检按 background-color 采样。 */
.base-btn--solid {
  background-color: var(--pencil);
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
  transform: translateY(-1px);
}
.base-btn--solid:not(:disabled):active {
  transform: translateY(1px);
}
.base-btn--solid:disabled {
  background-color: color-mix(in srgb, var(--pencil) 12%, var(--surface));
  border-color: color-mix(in srgb, var(--pencil) 28%, var(--border));
  color: color-mix(in srgb, var(--ink) 68%, transparent);
}

/* outline 轮廓次按钮（来源 ProjectDetail.cta） */
.base-btn--outline {
  background: transparent;
  border-color: var(--pencil);
  color: var(--pencil);
  transition: background 0.2s, color 0.2s, transform 0.16s ease;
}
.base-btn--outline:not(:disabled):hover {
  background: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-1px);
}
.base-btn--outline:not(:disabled):active {
  transform: translateY(1px);
}
.base-btn--outline:disabled {
  border-color: color-mix(in srgb, var(--pencil) 40%, var(--border));
  color: color-mix(in srgb, var(--pencil) 55%, var(--ink));
}

/* danger 色调：几何和状态与各变体一致，只把 --pencil 换成 --danger。 */
.base-btn--outline.is-danger {
  border-color: var(--danger);
  color: var(--danger);
}
.base-btn--outline.is-danger:not(:disabled):hover {
  background: var(--danger);
  color: var(--on-accent);
}
.base-btn--outline.is-danger:disabled {
  border-color: color-mix(in srgb, var(--danger) 40%, var(--border));
  color: color-mix(in srgb, var(--danger) 55%, var(--ink));
}
.base-btn--solid.is-danger {
  background-color: var(--danger);
  border-color: var(--danger);
}
.base-btn--solid.is-danger:disabled {
  background-color: color-mix(in srgb, var(--danger) 12%, var(--surface));
  border-color: color-mix(in srgb, var(--danger) 28%, var(--border));
  color: color-mix(in srgb, var(--ink) 68%, transparent);
}
.base-btn.is-danger:focus-visible {
  outline-color: var(--danger);
}

/* pill 胶囊 CTA（来源 Home.enter-cta） */
.base-btn--pill {
  border-radius: 999px;
  padding: 0.76rem 2.35rem;
  border-color: var(--pencil);
  background-color: var(--surface);
  color: var(--pencil);
  letter-spacing: 0.08em;
  font-size: 0.92rem;
  white-space: nowrap;
  transition: background 0.24s, color 0.24s, transform 0.24s, box-shadow 0.24s;
}
.base-btn--pill:not(:disabled):hover {
  background-color: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-2px);
  box-shadow: 0 0.8rem 2rem var(--shadow);
}
.base-btn--pill:not(:disabled):active {
  transform: translateY(0) scale(0.98);
}
.base-btn--pill:disabled {
  border-color: color-mix(in srgb, var(--pencil) 40%, var(--border));
  color: color-mix(in srgb, var(--pencil) 55%, var(--ink));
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
  transition: opacity 0.2s, background 0.2s, transform 0.16s ease;
}
.base-btn--icon:not(:disabled):hover {
  opacity: 1;
  background: var(--accent-soft);
  transform: scale(1.06);
}
.base-btn--icon:not(:disabled):active {
  transform: scale(0.94);
}
.base-btn--icon:disabled {
  opacity: 0.6;
}

.base-btn:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}

</style>
