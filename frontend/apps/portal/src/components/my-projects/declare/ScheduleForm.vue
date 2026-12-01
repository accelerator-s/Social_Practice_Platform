<!-- 申报第四步：实践行程 {phase, date, endDate} 行编辑。done 由运营侧维护，这里只透传不编辑。 -->
<template>
  <BaseFormItem stacked :label="$t('portal.myProjectEdit.stepSchedule')" required :error="error">
    <p v-if="!value.length" class="schedule-form__empty">
      {{ $t("portal.myProjectEdit.noSchedule") }}
    </p>

    <div v-for="(item, i) in value" :key="i" class="schedule-form__item">
      <div class="schedule-form__row">
        <BaseInput
          class="schedule-form__phase"
          :value="item.phase"
          :placeholder="$t('portal.myProjectEdit.schedulePhase')"
          @input="updateRow(i, { phase: $event })"
        />
        <BaseDateRangePicker
          class="schedule-form__date"
          :start="item.date"
          :end="item.endDate"
          @change="updateRow(i, { date: $event.start, endDate: $event.end })"
        />
        <button
          type="button"
          class="schedule-form__remove"
          :title="$t('portal.myProjectEdit.removeRow')"
          :aria-label="$t('portal.myProjectEdit.removeRow')"
          @click="removeRow(i)"
        >
          <BaseIcon name="trash" :size="18" />
        </button>
      </div>
      <div class="schedule-form__locations">
        <span class="schedule-form__locations-label">
          {{ $t("portal.myProjectEdit.scheduleLocations") }}
        </span>
        <LocationSeqPicker
          :locations="locations"
          :value="item.locations"
          @input="updateRow(i, { locations: $event })"
        />
      </div>
    </div>

    <button type="button" class="schedule-form__adder" @click="addRow">
      <BaseIcon name="plus" :size="15" />
      {{ $t("portal.myProjectEdit.addScheduleRow") }}
    </button>
  </BaseFormItem>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseDateRangePicker from "@shared/components/ui/form/BaseDateRangePicker.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import LocationSeqPicker from "../manage/LocationSeqPicker.vue";

export default {
  name: "ScheduleForm",
  components: { BaseFormItem, BaseInput, BaseDateRangePicker, BaseIcon, LocationSeqPicker },
  props: {
    value: { type: Array, default: () => [] },
    locations: { type: Array, default: () => [] },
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
      this.$emit("input", [
        ...this.value,
        { phase: "", date: "", endDate: "", done: false, locations: [] },
      ]);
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
  gap: 0.8rem;
}
.schedule-form__item + .schedule-form__item {
  margin-top: 1rem;
}
.schedule-form__locations {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: center;
  gap: 0.7rem;
  margin-top: 0.75rem;
}
.schedule-form__locations-label {
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--ink-secondary);
}
.schedule-form__locations >>> .seq-picker__empty {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.5;
  color: var(--ink-secondary);
  opacity: 1;
}
.schedule-form__phase,
.schedule-form__date {
  flex: 1 1 0;
  min-width: 0;
}
.schedule-form__remove {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  padding: 0;
  border: none;
  border-radius: var(--radius-sm);
  background: none;
  color: var(--ink);
  opacity: 0.6;
  cursor: pointer;
  transition: color 0.18s ease, opacity 0.18s ease, background 0.18s ease, transform 0.15s ease;
}
.schedule-form__remove:hover {
  opacity: 1;
  color: var(--danger);
  background: color-mix(in srgb, var(--danger) 8%, transparent);
  transform: scale(1.06);
}
.schedule-form__remove:active {
  transform: scale(0.96);
}
.schedule-form__adder {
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
.schedule-form__adder:hover {
  border-color: var(--pencil);
  color: var(--pencil);
  background: var(--accent-soft);
  transform: translateY(-1px);
}
.schedule-form__adder:active {
  transform: translateY(1px);
}
@media (max-width: 40rem) {
  .schedule-form__row {
    flex-wrap: wrap;
  }
  .schedule-form__phase {
    flex: 1 1 100%;
  }
  .schedule-form__date {
    flex: 1 1 auto;
  }
}
@media (max-width: 24rem) {
  .schedule-form__date { flex-basis: 100%; }
}
</style>
