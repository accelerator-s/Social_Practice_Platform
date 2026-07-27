<!-- 申报第四步：实践行程 {phase, date} 行编辑。done 由运营侧维护，这里只透传不编辑。 -->
<template>
  <BaseFormItem :label="$t('portal.myProjectEdit.stepSchedule')" required :error="error">
    <p v-if="!value.length" class="schedule-form__empty">
      {{ $t("portal.myProjectEdit.noSchedule") }}
    </p>

    <div v-for="(item, i) in value" :key="i" class="schedule-form__row">
      <BaseInput
        class="schedule-form__phase"
        :value="item.phase"
        :placeholder="$t('portal.myProjectEdit.schedulePhase')"
        @input="updateRow(i, { phase: $event })"
      />
      <BaseInput
        class="schedule-form__date"
        type="date"
        :value="item.date"
        @input="updateRow(i, { date: $event })"
      />
      <button type="button" class="schedule-form__remove" @click="removeRow(i)">
        {{ $t("portal.myProjectEdit.removeRow") }}
      </button>
    </div>

    <div class="schedule-form__adder">
      <BaseButton variant="outline" size="sm" @click="addRow">
        {{ $t("portal.myProjectEdit.addScheduleRow") }}
      </BaseButton>
    </div>
  </BaseFormItem>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";

export default {
  name: "ScheduleForm",
  components: { BaseFormItem, BaseInput, BaseButton },
  props: {
    value: { type: Array, default: () => [] },
    error: { type: String, default: "" },
  },
  methods: {
    updateRow(i, partial) {
      const next = this.value.slice();
      next[i] = { ...next[i], ...partial };
      this.$emit("input", next);
    },
    removeRow(i) {
      const next = this.value.slice();
      next.splice(i, 1);
      this.$emit("input", next);
    },
    addRow() {
      this.$emit("input", [...this.value, { phase: "", date: "", done: false }]);
    },
  },
};
</script>

<style scoped>
.schedule-form__empty {
  font-size: 0.85rem;
  opacity: 0.6;
}
.schedule-form__row {
  display: flex;
  align-items: center;
  gap: 0.6rem;
}
.schedule-form__row + .schedule-form__row {
  margin-top: 0.6rem;
}
.schedule-form__phase {
  flex: 1 1 auto;
}
.schedule-form__date {
  flex: 0 0 11rem;
}
.schedule-form__remove {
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
.schedule-form__remove:hover {
  opacity: 1;
  color: var(--danger);
}
.schedule-form__adder {
  margin-top: 0.8rem;
}
</style>
