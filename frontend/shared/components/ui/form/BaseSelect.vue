<!-- 下拉：自定义列表：触发器同输入框盒型，展开面板支持浅绿选中行 + 绿勾（原生 option 无法定制）。
     对外 API 与旧版一致：v-model / options / placeholder / id / disabled / required / invalid / ariaLabel，事件 input、blur。
     选项行用 mousedown.prevent 保持焦点在触发器上，真正失焦时才发 blur，保证 BaseForm 校验时序不变。 -->
<template>
  <div class="base-select" :class="{ 'is-invalid': invalid, 'is-disabled': disabled, 'is-open': open }">
    <button
      ref="trigger"
      type="button"
      class="base-select__trigger"
      :id="id || null"
      :disabled="disabled"
      aria-haspopup="listbox"
      :aria-expanded="open ? 'true' : 'false'"
      :aria-label="ariaLabel || null"
      :aria-required="required ? 'true' : null"
      :aria-invalid="invalid ? 'true' : null"
      :aria-activedescendant="open && activeIndex >= 0 ? optionId(activeIndex) : null"
      @click="toggle"
      @keydown="onKeydown"
      @blur="onBlur"
    >
      <span class="base-select__label" :class="{ 'is-placeholder': !selectedOption }">
        {{ selectedOption ? selectedOption.label : placeholder }}
      </span>
      <BaseIcon name="chevron-down" :size="18" class="base-select__chevron" />
    </button>

    <transition name="select-drop">
      <ul
        v-if="open"
        ref="list"
        class="base-select__list"
        role="listbox"
        @mousedown.prevent
      >
        <li
          v-for="(opt, i) in normalizedOptions"
          :key="opt.value"
          :id="optionId(i)"
          class="base-select__option"
          role="option"
          :aria-selected="isSelected(opt) ? 'true' : 'false'"
          :class="{ 'is-selected': isSelected(opt), 'is-active': i === activeIndex }"
          @mouseenter="activeIndex = i"
          @click="select(opt)"
        >
          <span class="base-select__option-label">{{ opt.label }}</span>
          <BaseIcon v-if="isSelected(opt)" name="check" :size="16" class="base-select__check" />
        </li>
      </ul>
    </transition>
  </div>
</template>

<script>
import BaseIcon from "../BaseIcon.vue";

export default {
  name: "BaseSelect",
  components: { BaseIcon },
  props: {
    value: { type: [String, Number], default: "" },
    // options：字符串数组或 {value,label} 数组。
    options: { type: Array, default: () => [] },
    placeholder: { type: String, default: "" },
    id: { type: String, default: "" },
    disabled: { type: Boolean, default: false },
    required: { type: Boolean, default: false },
    invalid: { type: Boolean, default: false },
    ariaLabel: { type: String, default: "" },
  },
  data() {
    return { open: false, activeIndex: -1 };
  },
  computed: {
    normalizedOptions() {
      return this.options.map((o) =>
        typeof o === "object" ? o : { value: o, label: o }
      );
    },
    selectedOption() {
      // 字符串化比较，兼容旧原生 select 的数字/字符串混用。
      return (
        this.normalizedOptions.find((o) => String(o.value) === String(this.value)) || null
      );
    },
  },
  beforeDestroy() {
    this.open = false;
  },
  methods: {
    optionId(i) {
      return `${this.id || `base-select-${this._uid}`}-opt-${i}`;
    },
    isSelected(opt) {
      return String(opt.value) === String(this.value);
    },
    toggle() {
      if (this.open) {
        this.open = false;
      } else {
        this.openList();
      }
    },
    openList() {
      if (this.disabled || !this.normalizedOptions.length) return;
      this.open = true;
      const idx = this.selectedOption
        ? this.normalizedOptions.indexOf(this.selectedOption)
        : 0;
      this.activeIndex = idx;
      this.$nextTick(() => this.scrollActiveIntoView());
    },
    select(opt) {
      this.$emit("input", opt.value);
      this.open = false;
    },
    onBlur(e) {
      // 焦点真正离开时才关面板并转发 blur；选项 mousedown 已 prevent，不会走到这里。
      this.open = false;
      this.$emit("blur", e);
    },
    onKeydown(e) {
      const count = this.normalizedOptions.length;
      if (!count) return;
      switch (e.key) {
        case "ArrowDown":
          e.preventDefault();
          if (!this.open) this.openList();
          else this.moveActive(this.activeIndex + 1);
          break;
        case "ArrowUp":
          e.preventDefault();
          if (!this.open) this.openList();
          else this.moveActive(this.activeIndex - 1);
          break;
        case "Home":
          if (this.open) {
            e.preventDefault();
            this.moveActive(0);
          }
          break;
        case "End":
          if (this.open) {
            e.preventDefault();
            this.moveActive(count - 1);
          }
          break;
        case "Enter":
        case " ":
          e.preventDefault();
          if (!this.open) this.openList();
          else if (this.activeIndex >= 0) this.select(this.normalizedOptions[this.activeIndex]);
          break;
        case "Escape":
          if (this.open) {
            e.preventDefault();
            this.open = false;
          }
          break;
        case "Tab":
          this.open = false;
          break;
      }
    },
    moveActive(idx) {
      const count = this.normalizedOptions.length;
      this.activeIndex = Math.max(0, Math.min(count - 1, idx));
      this.scrollActiveIntoView();
    },
    scrollActiveIntoView() {
      const list = this.$refs.list;
      if (!list || this.activeIndex < 0) return;
      const el = list.children[this.activeIndex];
      if (el && el.scrollIntoView) el.scrollIntoView({ block: "nearest" });
    },
  },
};
</script>

<style scoped>
.base-select {
  position: relative;
  display: block;
}
.base-select__trigger {
  font-family: inherit;
  font-size: 16px; /* ≥16px 防 iOS 聚焦缩放 */
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  width: 100%;
  padding: 0.6rem 0.7rem 0.6rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.18s, box-shadow 0.18s, transform 0.16s ease;
}
.base-select:not(.is-disabled) .base-select__trigger:hover {
  transform: translateY(-1px);
}
.base-select:not(.is-disabled) .base-select__trigger:active {
  transform: translateY(1px);
}
.base-select__trigger:focus {
  outline: none;
  border-color: var(--pencil);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent);
}
.base-select.is-invalid .base-select__trigger {
  border-color: var(--danger);
}
.base-select.is-disabled .base-select__trigger {
  background: var(--placeholder);
  color: var(--ink-secondary);
  cursor: default;
}
.base-select__label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.base-select__label.is-placeholder {
  color: var(--ink-secondary);
}
.base-select__chevron {
  flex: none;
  opacity: 0.7;
  color: var(--ink);
  transition: transform 0.18s ease;
}
.base-select.is-open .base-select__chevron {
  transform: rotate(180deg);
}
.base-select__list {
  position: absolute;
  z-index: 30;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  max-height: 16rem;
  overflow-y: auto;
  margin: 0;
  padding: 0.3rem;
  list-style: none;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  box-shadow: 0 8px 24px var(--shadow);
}
.base-select__option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.6rem;
  padding: 0.55rem 0.65rem;
  border-radius: 6px;
  font-size: 0.95rem;
  color: var(--ink);
  cursor: pointer;
}
.base-select__option.is-active {
  background: var(--paper);
}
.base-select__option.is-selected {
  background: var(--accent-soft);
  color: var(--pencil);
}
.base-select__option-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.base-select__check {
  flex: none;
}

.select-drop-enter-active,
.select-drop-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.select-drop-enter,
.select-drop-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
