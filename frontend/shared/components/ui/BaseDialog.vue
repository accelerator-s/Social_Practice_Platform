<!-- 弹窗：遮罩 + 居中实心面板 + 关闭按钮。
     用法：<BaseDialog :open="show" title="提示" @close="show=false">正文<template #footer>…</template></BaseDialog>
     打开时锁定背景滚动、限制焦点在弹窗内；关闭后恢复原焦点。 -->
<template>
  <transition name="dialog">
    <div
      v-if="open"
      ref="mask"
      class="base-dialog__mask"
      @mousedown.self="onMaskClick"
    >
      <div
        ref="panel"
        class="base-dialog__panel"
        :class="`base-dialog__panel--${size}`"
        role="dialog"
        aria-modal="true"
        :aria-labelledby="title || $slots.header ? `dialog-title-${_uid}` : null"
        @keydown.tab="trapTab"
        tabindex="-1"
        @keydown.esc="$emit('close')"
      >
        <header :id="`dialog-title-${_uid}`" v-if="title || $slots.header" class="base-dialog__head">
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
    document.addEventListener("focusin", this.rememberFocus, true);
    if (this.open) {
      this._lockScroll();
      this.$nextTick(() => {
        if (this.$refs.panel) this.$refs.panel.focus();
      });
    }
  },
  beforeDestroy() {
    document.removeEventListener("focusin", this.rememberFocus, true);
    this._unlockScroll();
  },
  methods: {
    rememberFocus(event) {
      if (!this.open && event.target !== document.body) this._lastOutsideFocus = event.target;
    },
    onMaskClick() {
      if (this.closeOnMask) this.$emit("close");
    },
    focusableElements() {
      return [...this.$refs.panel.querySelectorAll('button, a[href], input, select, textarea, [tabindex]')]
        .filter((el) => !el.disabled && el.tabIndex >= 0 && el.getClientRects().length);
    },
    trapTab(event) {
      const items = this.focusableElements();
      const first = items[0];
      const last = items[items.length - 1];
      if (!first) { event.preventDefault(); this.$refs.panel.focus(); return; }
      if (event.shiftKey && (document.activeElement === first || document.activeElement === this.$refs.panel)) {
        event.preventDefault(); last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault(); first.focus();
      }
    },
    _lockScroll() {
      if (this._prevOverflow !== undefined) return;
      // 异步操作禁用触发按钮时，浏览器可能先把焦点移到 body。
      this._trigger = document.activeElement === document.body
        ? this._lastOutsideFocus : document.activeElement;
      this.$nextTick(() => {
        if (!this.open || !this.$refs.mask) return;
        this._inertNodes = [];
        let branch = this.$refs.mask;
        while (branch && branch !== document.body) {
          for (const node of branch.parentElement.children) {
            if (node !== branch) { this._inertNodes.push([node, node.inert]); node.inert = true; }
          }
          branch = branch.parentElement;
        }
      });
      this._prevOverflow = document.body.style.overflow;
      document.body.style.overflow = "hidden";
    },
    _unlockScroll() {
      for (const [node, previous] of this._inertNodes || []) node.inert = previous;
      this._inertNodes = [];
      if (this._trigger && this._trigger.isConnected) this._trigger.focus();
      this._trigger = null;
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
  background: rgba(15, 18, 20, 0.45);
}
.base-dialog__panel {
  width: 100%;
  max-height: 86vh;
  overflow-y: auto;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  box-shadow: 0 1.4rem 3.2rem var(--shadow);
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
  font-size: 1.2rem;
  font-weight: 600;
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
  transition: opacity 0.2s, background 0.2s, transform 0.18s ease;
}
.base-dialog__close:hover {
  opacity: 1;
  background: var(--accent-soft);
  transform: rotate(8deg) scale(1.05);
}
.base-dialog__close:active {
  transform: rotate(0) scale(0.92);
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
</style>
