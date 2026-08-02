<!-- 申报第三步：预期成果，纯字符串行编辑。 -->
<template>
  <BaseFormItem stacked :label="$t('portal.myProjectEdit.stepOutcomesPlan')" required :error="error">
    <p v-if="!value.length" class="plan-form__empty">
      {{ $t("portal.myProjectEdit.noOutcomesPlan") }}
    </p>

    <div v-for="(item, i) in value" :key="i" class="plan-form__row">
      <BaseInput
        class="plan-form__input"
        :value="item"
        :placeholder="$t('portal.myProjectEdit.outcomesPlanPlaceholder')"
        @input="updateRow(i, $event)"
      />
      <button
        type="button"
        class="plan-form__remove"
        :title="$t('portal.myProjectEdit.removeRow')"
        :aria-label="$t('portal.myProjectEdit.removeRow')"
        @click="removeRow(i)"
      >
        <BaseIcon name="trash" :size="18" />
      </button>
    </div>

    <button type="button" class="plan-form__adder" @click="addRow">
      <BaseIcon name="plus" :size="15" />
      {{ $t("portal.myProjectEdit.addOutcomesPlan") }}
    </button>
  </BaseFormItem>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";

export default {
  name: "OutcomesPlanForm",
  components: { BaseFormItem, BaseInput, BaseIcon },
  props: {
    value: { type: Array, default: () => [] },
    error: { type: String, default: "" },
  },
  methods: {
    updateRow(i, text) {
      const next = this.value.slice();
      next[i] = text;
      this.$emit("input", next);
    },
    removeRow(i) {
      const next = this.value.slice();
      next.splice(i, 1);
      this.$emit("input", next);
    },
    addRow() {
      this.$emit("input", [...this.value, ""]);
    },
  },
};
</script>

<style scoped>
.plan-form__empty {
  font-size: 0.85rem;
  opacity: 0.6;
}
.plan-form__row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
}
.plan-form__row + .plan-form__row {
  margin-top: 0.8rem;
}
.plan-form__input {
  flex: 1 1 0;
  min-width: 0;
}
.plan-form__remove {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2.2rem;
  height: 2.2rem;
  padding: 0;
  border: none;
  border-radius: var(--radius-sm);
  background: none;
  color: var(--ink);
  opacity: 0.6;
  cursor: pointer;
  transition: color 0.18s ease, opacity 0.18s ease, background 0.18s ease, transform 0.15s ease;
}
.plan-form__remove:hover {
  opacity: 1;
  color: var(--danger);
  background: color-mix(in srgb, var(--danger) 8%, transparent);
  transform: scale(1.06);
}
.plan-form__remove:active {
  transform: scale(0.96);
}
.plan-form__adder {
  display: inline-flex;
  align-self: flex-start;
  align-items: center;
  gap: 0.45rem;
  margin-top: 1rem;
  padding: 0.62rem 1.4rem;
  border: 1px dashed color-mix(in srgb, var(--ink) 32%, transparent);
  border-radius: var(--radius-sm);
  background: none;
  font-family: inherit;
  font-size: 0.9rem;
  color: var(--ink);
  cursor: pointer;
  transition: border-color 0.18s ease, color 0.18s ease, background 0.18s ease,
    transform 0.15s ease;
}
.plan-form__adder:hover {
  border-color: var(--pencil);
  color: var(--pencil);
  background: var(--accent-soft);
  transform: translateY(-1px);
}
.plan-form__adder:active {
  transform: translateY(1px);
}
</style>
