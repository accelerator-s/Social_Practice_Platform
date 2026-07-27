<!-- 申报第三步：预期成果，纯字符串行编辑。 -->
<template>
  <BaseFormItem :label="$t('portal.myProjectEdit.stepOutcomesPlan')" required :error="error">
    <p v-if="!value.length" class="plan-form__empty">
      {{ $t("portal.myProjectEdit.noOutcomesPlan") }}
    </p>

    <div v-for="(item, i) in value" :key="i" class="plan-form__row">
      <BaseInput
        :value="item"
        :placeholder="$t('portal.myProjectEdit.outcomesPlanPlaceholder')"
        @input="updateRow(i, $event)"
      />
      <button type="button" class="plan-form__remove" @click="removeRow(i)">
        {{ $t("portal.myProjectEdit.removeRow") }}
      </button>
    </div>

    <div class="plan-form__adder">
      <BaseButton variant="outline" size="sm" @click="addRow">
        {{ $t("portal.myProjectEdit.addOutcomesPlan") }}
      </BaseButton>
    </div>
  </BaseFormItem>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";

export default {
  name: "OutcomesPlanForm",
  components: { BaseFormItem, BaseInput, BaseButton },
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
  gap: 0.6rem;
}
.plan-form__row + .plan-form__row {
  margin-top: 0.6rem;
}
.plan-form__remove {
  font-family: inherit;
  font-size: 0.78rem;
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  color: var(--ink);
  opacity: 0.7;
  white-space: nowrap;
}
.plan-form__remove:hover {
  opacity: 1;
  color: var(--danger);
}
.plan-form__adder {
  margin-top: 0.8rem;
}
</style>
