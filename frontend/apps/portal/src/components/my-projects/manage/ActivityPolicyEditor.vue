<template>
  <fieldset class="activity-rules" :disabled="disabled">
    <legend>{{ $t('portal.activityRules.title') }}</legend>
    <div class="activity-rules__fields">
      <BaseFormItem stacked :label="$t('portal.activityRules.mode')" :for-id="`${fieldId}-mode`">
        <BaseSelect :id="`${fieldId}-mode`" :value="value.mode" :options="modes" :disabled="disabled" @input="set('mode', $event)" />
      </BaseFormItem>
      <BaseFormItem stacked :label="$t('portal.activityRules.startTime')" :for-id="`${fieldId}-start`">
        <BaseTimePicker :input-id="`${fieldId}-start`" class="activity-rules__time" :disabled="disabled" :value="value.startTime || '09:00'" @input="set('startTime', $event)" />
      </BaseFormItem>
      <BaseFormItem stacked :label="$t('portal.activityRules.deadline')" required :for-id="`${fieldId}-deadline`">
        <BaseDateTimeField :input-id="`${fieldId}-deadline`" :disabled="disabled" :value="value.registrationDeadline || ''" @input="set('registrationDeadline', $event)" />
      </BaseFormItem>
      <BaseFormItem stacked :label="$t('portal.activityRules.cancelDeadlineLabel')" :for-id="`${fieldId}-cancel`">
        <BaseDateTimeField :input-id="`${fieldId}-cancel`" :disabled="disabled" :value="value.cancelDeadline || ''" @input="set('cancelDeadline', $event)" />
        <p class="activity-rules__hint">{{ $t('portal.activityRules.cancelDeadlineHint') }}</p>
      </BaseFormItem>
    </div>
    <div class="activity-rules__toggles">
      <label v-for="key in toggleKeys" :key="key" class="activity-rules__toggle">
        <input type="checkbox" :checked="value[key]" @change="set(key, $event.target.checked)" />
        <span>{{ $t(`portal.activityRules.${toggleLabels[key]}`) }}</span>
      </label>
    </div>
    <p v-if="value.mode === 'required'" class="activity-rules__hint">{{ $t('portal.activityRules.requiredHint') }}</p>
    <p v-if="disabled" class="activity-rules__hint">{{ $t('portal.activityRules.locked') }}</p>
  </fieldset>
</template>
<script>
import BaseFormItem from '@shared/components/ui/form/BaseFormItem.vue';
import BaseSelect from '@shared/components/ui/form/BaseSelect.vue';
import BaseTimePicker from '@shared/components/ui/form/BaseTimePicker.vue';
import BaseDateTimeField from '@shared/components/ui/form/BaseDateTimeField.vue';

export default {
  components: { BaseFormItem, BaseSelect, BaseTimePicker, BaseDateTimeField },
  props: { value: { type: Object, required: true }, disabled: Boolean },
  computed: {
    fieldId() { return `activity-policy-${this._uid}`; },
    modes() {
      return ['optional', 'required', ...(this.value.mode === 'choice' ? ['choice'] : [])]
        .map(value => ({ value, label: this.$t(`portal.activityRules.${value}`) }));
    },
    toggleKeys() {
      return ['reviewRequired', 'deadlineReminder', 'startReminder', ...(this.value.mode === 'required' ? [] : ['preventConflict'])];
    },
    toggleLabels() {
      return { reviewRequired: 'review', deadlineReminder: 'deadlineReminder', startReminder: 'startReminder', preventConflict: 'conflict' };
    },
  },
  methods: {
    set(key, value) {
      this.$emit('input', { ...this.value, [key]: value, ...(key === 'mode' && value === 'required' ? { preventConflict: false } : {}) });
    },
  },
};
</script>
<style scoped>
.activity-rules { min-width:0; margin:0; padding:1.25rem; border:1px solid var(--border); border-radius:var(--radius-sm); background:var(--surface); }
.activity-rules legend { padding:0 0.4rem; font-weight:600; font-size:1rem; line-height:1.5; }
.activity-rules__fields { display:grid; grid-template-columns:repeat(auto-fit,minmax(min(100%,22rem),1fr)); gap:1.25rem; }
.activity-rules__fields > * { min-width:0; }
.activity-rules__time { max-width:7.5rem; }
.activity-rules__toggles { display:grid; gap:0.875rem; margin-top:1.25rem; padding-top:1.25rem; border-top:1px solid var(--border); }
.activity-rules__toggle { display:flex; align-items:center; gap:0.65rem; font-size:0.875rem; line-height:1.5; cursor:pointer; }
.activity-rules__toggle input { flex:none; width:0.95rem; height:0.95rem; margin:0; accent-color:var(--pencil); cursor:pointer; }
.activity-rules:disabled .activity-rules__toggle { cursor:default; }
.activity-rules__hint { margin:0; font-size:0.875rem; line-height:1.75; color:var(--ink-secondary); }
.activity-rules > .activity-rules__hint { margin-top:0.875rem; }
.activity-rules >>> .base-input::placeholder,
.activity-rules >>> .base-select__label,
.activity-rules >>> .base-select__option,
.activity-rules >>> .drp__placeholder { font-size:0.875rem; }
.activity-rules >>> .date-time-field .drp__field,
.activity-rules >>> .date-time-field .base-input,
.activity-rules__time { height:2.25rem; }
@media(max-width:48rem) { .activity-rules { padding:1rem; } }
</style>
