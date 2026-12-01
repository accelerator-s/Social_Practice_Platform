<!-- 成果类型选择：五种类型平铺成图标卡，一眼看清能交什么、每种的格式限制。 -->
<template>
  <div class="type-picker" role="radiogroup" :aria-label="$t('outcome.type')">
    <button
      v-for="option in options"
      :id="option.value === value ? inputId : null"
      :key="option.value"
      type="button"
      role="radio"
      class="type-picker__option"
      :class="{ 'is-active': option.value === value }"
      :aria-checked="option.value === value ? 'true' : 'false'"
      :disabled="disabled"
      @click="$emit('input', option.value)"
    >
      <BaseIcon :name="option.icon" :size="22" />
      <span class="type-picker__label">{{ option.label }}</span>
      <span class="type-picker__hint">{{ option.hint }}</span>
    </button>
  </div>
</template>

<script>
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import { OUTCOME_TYPE_ICONS } from "@shared/data/outcome-media.js";

const TYPES = ["image", "video", "article", "text", "link"];

export default {
  name: "OutcomeTypePicker",
  components: { BaseIcon },
  props: {
    value: { type: String, default: "image" },
    inputId: { type: String, default: "" },
    disabled: { type: Boolean, default: false },
  },
  computed: {
    options() {
      return TYPES.map((value) => ({
        value,
        icon: OUTCOME_TYPE_ICONS[value],
        label: this.$t(`outcome.${value}`),
        hint: this.$t(`outcome.typeHint.${value}`),
      }));
    },
  },
};
</script>

<style scoped>
.type-picker {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 0.5rem;
}
.type-picker__option {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.3rem;
  min-width: 0;
  padding: 0.7rem 0.75rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink-secondary);
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.18s ease, background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}
.type-picker__option:hover:not(:disabled) {
  border-color: var(--pencil);
  color: var(--pencil);
  transform: translateY(-1px);
}
.type-picker__option.is-active {
  border-color: var(--pencil);
  background: var(--accent-soft);
  color: var(--pencil);
}
.type-picker__option:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}
.type-picker__option:disabled { cursor: not-allowed; opacity: 0.6; }
.type-picker__label {
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--ink);
  line-height: 1.4;
}
.type-picker__hint {
  font-size: 0.72rem;
  line-height: 1.45;
  color: var(--ink-secondary);
}
@media (max-width: 48rem) {
  .type-picker { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
