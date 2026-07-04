<!-- 弹窗 —— 遮罩 + 居中面板（BaseCard 风格，radius 8px）+ 关闭按钮。新增组件（现无）。
     用法：<BaseDialog :open="show" title="提示" @close="show=false">正文<template #footer>…</template></BaseDialog>
     行为：ESC 关闭、点遮罩关闭、打开时锁 body 滚动并聚焦面板。淡入+轻微缩放（对齐 0.24s 体系）。 -->
<template>
  <transition name="dialog">
    <div
      v-if="open"
      class="base-dialog__mask"
      @mousedown.self="onMaskClick"
    >
      <div
        ref="panel"
        class="base-dialog__panel"
        :class="`base-dialog__panel--${size}`"
        role="dialog"
        aria-modal="true"
        tabindex="-1"
        @keydown.esc="$emit('close')"
      >
        <header v-if="title || $slots.header" class="base-dialog__head">
          <slot name="header">
            <h3 class="base-dialog__title">{{ title }}</h3>
          </slot>
          <button
            type="button"
            class="base-dialog__close"
            :aria-label="$t('common.dialog.close')"
            @click="$emit('close')"
          >
            <BaseIcon name="close" :size="20" />
          </button>
        </header>
        <div class="base-dialog__body">
          <slot />
        </div>
        <footer v-if="$slots.footer" class="base-dialog__footer">
          <slot name="footer" />
        </footer>
      </div>
    </div>
  </transition>
</template>

<script>
import BaseIcon from "./BaseIcon.vue";

export default {
  name: "BaseDialog",
  components: { BaseIcon },
  props: {
    open: { type: Boolean, default: false },
    title: { type: String, default: "" },
    size: {
      type: String,
      default: "md",
      validator: (v) => ["sm", "md", "lg"].includes(v),
    },
    // 点遮罩是否关闭（默认 true）。
    closeOnMask: { type: Boolean, default: true },
  },
  watch: {
    open(val) {
      if (val) {
        this._lockScroll();
        this.$nextTick(() => {
          if (this.$refs.panel) this.$refs.panel.focus();
        });
      } else {
        this._unlockScroll();
      }
    },
  },
  mounted() {
    if (this.open) {
      this._lockScroll();
      this.$nextTick(() => {
        if (this.$refs.panel) this.$refs.panel.focus();
      });
    }
  },
  beforeDestroy() {
    this._unlockScroll();
  },
  methods: {
    onMaskClick() {
      if (this.closeOnMask) this.$emit("close");
    },
    _lockScroll() {
      this._prevOverflow = document.body.style.overflow;
      document.body.style.overflow = "hidden";
    },
    _unlockScroll() {
      if (this._prevOverflow !== undefined) {
        document.body.style.overflow = this._prevOverflow;
        this._prevOverflow = undefined;
      }
    },
  },
};
</script>

<style scoped>
.base-dialog__mask {
  position: fixed;
  inset: 0;
  z-index: 40;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.2rem;
  background: color-mix(in srgb, var(--shadow) 88%, transparent);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
}
.base-dialog__panel {
  width: 100%;
  max-height: 86vh;
  overflow-y: auto;
  background: color-mix(in srgb, var(--surface) 96%, transparent);
  border: 1px solid var(--border);
  border-radius: 8px;
  box-shadow: 0 1.4rem 3.2rem var(--shadow);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  outline: none;
}
.base-dialog__panel--sm {
  max-width: 22rem;
}
.base-dialog__panel--md {
  max-width: 30rem;
}
.base-dialog__panel--lg {
  max-width: 44rem;
}
.base-dialog__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1.2rem 1.4rem 0.6rem;
}
.base-dialog__title {
  font-family: "ShipleyRegular", serif;
  font-size: 1.3rem;
  color: var(--ink);
}
.base-dialog__close {
  border: none;
  background: transparent;
  color: var(--ink);
  opacity: 0.7;
  border-radius: 6px;
  padding: 0.2rem;
  display: inline-flex;
  transition: opacity 0.2s, background 0.2s;
}
.base-dialog__close:hover {
  opacity: 1;
  background: var(--border);
}
.base-dialog__body {
  padding: 0.6rem 1.4rem 1.2rem;
  font-size: 0.95rem;
  line-height: 1.65;
  color: var(--ink);
}
.base-dialog__footer {
  display: flex;
  justify-content: flex-end;
  gap: 0.8rem;
  padding: 0 1.4rem 1.4rem;
}

.dialog-enter-active,
.dialog-leave-active {
  transition: opacity 0.24s ease;
}
.dialog-enter-active .base-dialog__panel,
.dialog-leave-active .base-dialog__panel {
  transition: transform 0.24s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.24s ease;
}
.dialog-enter,
.dialog-leave-to {
  opacity: 0;
}
.dialog-enter .base-dialog__panel,
.dialog-leave-to .base-dialog__panel {
  opacity: 0;
  transform: translateY(10px) scale(0.96);
}
@media (prefers-reduced-motion: reduce) {
  .dialog-enter-active,
  .dialog-leave-active,
  .dialog-enter-active .base-dialog__panel,
  .dialog-leave-active .base-dialog__panel {
    transition: opacity 0.24s ease;
  }
  .dialog-enter .base-dialog__panel,
  .dialog-leave-to .base-dialog__panel {
    transform: none;
  }
}
</style>
