<template>
  <section class="selection-groups" :class="{ 'is-editing': editing }" :aria-label="t('title')">
    <div class="selection-groups__head">
      <h3>{{ t('title') }}</h3>
    </div>
    <ul v-if="groups.length && !editing" class="selection-groups__saved">
      <li v-for="group in groups" :key="group.name">
        <div>
          <h4>{{ group.name }}</h4>
          <p>{{ ruleText(group.items.length, group.choices, group.countMode) }} · {{ t('deadlineValue', { date: displayDeadline(group.deadline) }) }}</p>
          <p v-if="group.items.some(isOccupied)">{{ t('locked') }}</p>
        </div>
        <BaseButton size="sm" variant="outline" :disabled="group.items.some(isOccupied)" @click="start(group)">{{ $t('portal.activitiesPanel.edit') }}</BaseButton>
      </li>
    </ul>
    <button v-if="!editing" type="button" class="selection-groups__add" @click="start()">
      <BaseIcon name="plus" :size="16" />
      {{ t('add') }}
    </button>
    <form v-if="editing" class="selection-groups__form" novalidate @submit.prevent="save">
      <fieldset class="selection-groups__options" :disabled="saving">
        <legend>{{ t('activities') }} <span>{{ t('selected', { n: form.activityIds.length }) }}</span></legend>
        <div class="selection-groups__option-list">
        <label v-for="activity in activities" :key="activity.id" class="selection-groups__option" :class="{ 'is-disabled': !!unavailableReason(activity), 'is-selected': form.activityIds.includes(activity.id) }">
          <input v-model="form.activityIds" type="checkbox" :value="activity.id" :disabled="!!unavailableReason(activity)" />
          <span>
            <strong :title="activity.title">{{ activity.title }}</strong>
            <span class="selection-groups__date">{{ activity.date }}<template v-if="activity.endDate && activity.endDate !== activity.date"> — {{ activity.endDate }}</template><template v-if="activity.place"> · {{ activity.place }}</template><span v-if="unavailableReason(activity)" class="selection-groups__reason"> · {{ unavailableReason(activity) }}</span></span>
          </span>
        </label>
        </div>
      </fieldset>
      <div class="selection-groups__settings">
        <BaseFormItem stacked :label="t('name')" :for-id="`${fieldId}-name`">
          <BaseInput :id="`${fieldId}-name`" v-model="form.group" :placeholder="t('namePlaceholder')" maxlength="40" :disabled="saving || !!originalName" :invalid="!!errors.name" />
        </BaseFormItem>
        <BaseFormItem stacked :label="t('requirement')" :for-id="`${fieldId}-count-mode`">
          <div class="selection-groups__requirement">
            <BaseSelect :id="`${fieldId}-count-mode`" v-model="form.countMode" :options="countModeOptions" :disabled="saving" />
            <BaseSelect v-model="form.choices" :options="countOptions" :placeholder="t('selectFirst')" :disabled="saving || !form.activityIds.length" :invalid="!!errors.count" />
          </div>
        </BaseFormItem>
        <BaseFormItem class="selection-groups__deadline" stacked :label="t('deadline')" :for-id="`${fieldId}-deadline`">
          <BaseDateTimeField :input-id="`${fieldId}-deadline`" v-model="form.registrationDeadline" :disabled="saving" />
        </BaseFormItem>
      </div>
      <p class="selection-groups__preview" aria-live="polite">{{ form.activityIds.length ? ruleText(form.activityIds.length, form.choices, form.countMode) : t('selectFirst') }}</p>
      <div class="selection-groups__actions">
        <BaseButton type="submit" size="sm" :loading="saving">{{ t('save') }}</BaseButton>
        <BaseButton size="sm" variant="outline" :disabled="saving" @click="editing = false">{{ $t('portal.activitiesPanel.cancel') }}</BaseButton>
      </div>
    </form>
  </section>
</template>

<script>
import { apiPath, http } from '@shared/data/http-client.js';
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseButton from '@shared/components/ui/BaseButton.vue';
import BaseFormItem from '@shared/components/ui/form/BaseFormItem.vue';
import BaseInput from '@shared/components/ui/form/BaseInput.vue';
import BaseSelect from '@shared/components/ui/form/BaseSelect.vue';
import BaseDateTimeField from '@shared/components/ui/form/BaseDateTimeField.vue';

const emptyForm = () => ({ group: '', activityIds: [], countMode: 'exact', choices: 1, registrationDeadline: '' });

export default {
  name: 'ActivitySelectionGroups',
  components: { BaseIcon, BaseButton, BaseFormItem, BaseInput, BaseSelect, BaseDateTimeField },
  props: {
    open: { type: Boolean, default: false },
    projectId: { type: String, required: true },
    activities: { type: Array, default: () => [] },
    applications: { type: Array, default: () => [] },
  },
  data() {
    return { saving: false, originalName: '', form: emptyForm(), errors: {}, error: '', notice: '', deadlineMessage: '' };
  },
  computed: {
    validationMessages() {
      return [...new Set([...Object.values(this.errors), this.deadlineMessage, this.error].filter(Boolean))];
    },
    editing: {
      get() { return this.open; },
      set(open) { this.$emit('update:open', open); },
    },
    fieldId() { return `selection-group-${this._uid}`; },
    groups() {
      const groups = [];
      for (const activity of this.activities) {
        const policy = activity.policy;
        if (policy?.mode !== 'choice') continue;
        let group = groups.find(item => item.name === policy.group);
        if (!group) {
          group = { name: policy.group, countMode: policy.countMode, choices: policy.choices, deadline: policy.registrationDeadline, items: [] };
          groups.push(group);
        }
        group.items.push(activity);
      }
      return groups;
    },
    countModeOptions() {
      return [
        { value: 'exact', label: this.t('countExact') },
        { value: 'min', label: this.t('countMin') },
        { value: 'max', label: this.t('countMax') },
      ];
    },
    countOptions() {
      return Array.from({ length: this.form.activityIds.length + 1 }, (_, i) => ({ value: i, label: this.t('items', { n: i }) }));
    },
  },
  watch: {
    open() { this.deadlineMessage = ''; },
    'form.activityIds'(ids) {
      this.form.choices = Math.max(0, Math.min(Number(this.form.choices), ids.length));
    },
    projectId() { this.editing = false; this.notice = ''; },
  },
  methods: {
    t(key, params) { return this.$t(`portal.activitySelection.${key}`, params); },
    ruleText(n, m, countMode) {
      const key = { exact: 'ruleExact', min: 'ruleMin', max: 'ruleMax' }[countMode];
      return this.t(key, { n, m });
    },
    displayDeadline(value) { return (value || '').replace('T', ' ').slice(0, 16); },
    isOccupied(activity) {
      return activity.enrolled > 0 || this.applications.some(item => String(item.activityId) === String(activity.id) && ['pending', 'approved'].includes(item.status));
    },
    unavailableReason(activity) {
      if (activity.policy?.mode === 'required') return this.t('required');
      if (activity.policy?.mode === 'choice' && activity.policy.group !== this.originalName) return this.t('otherGroup', { name: activity.policy.group });
      if (this.isOccupied(activity)) return this.t('occupied');
      return '';
    },
    start(group) {
      this.originalName = group?.name || '';
      this.form = group
        ? { group: group.name, activityIds: group.items.map(item => item.id), countMode: group.countMode, choices: group.choices, registrationDeadline: group.deadline }
        : emptyForm();
      this.errors = {}; this.error = ''; this.notice = ''; this.editing = true;
    },
    async save() {
      if (this.saving) return;
      this.errors = {}; this.error = ''; this.deadlineMessage = '';
      const name = this.form.group.trim();
      const selected = this.activities.filter(item => this.form.activityIds.includes(item.id));
      if (!name) this.errors.name = this.t('nameRequired');
      else if (!this.originalName && this.groups.some(group => group.name === name)) this.errors.name = this.t('duplicate');
      if (!selected.length) this.errors.count = this.t('selectFirst');
      else if (!Number.isInteger(Number(this.form.choices)) || this.form.choices < 0 || this.form.choices > selected.length) this.errors.count = this.t('countInvalid');
      const deadline = this.form.registrationDeadline;
      if (!deadline) this.deadlineMessage = this.t('deadlineRequired');
      else if (selected.some(item => deadline > `${item.date}T${item.policy?.startTime || '09:00'}`)) this.deadlineMessage = this.t('deadlineHint');
      if (selected.some(item => this.unavailableReason(item))) this.error = this.t('changed');
      if (Object.keys(this.errors).length || this.error || this.deadlineMessage) {
        this.$notify(this.validationMessages);
        return;
      }
      this.saving = true;
      try {
        await http(apiPath(`/workspace/projects/${encodeURIComponent(this.projectId)}/activity-selection-group`), {
          method: 'PUT', body: JSON.stringify({ ...this.form, group: name, choices: Number(this.form.choices) }),
        });
        this.editing = false; this.notice = this.$notify(this.t('saved')); this.$emit('saved');
      } catch (e) { this.error = e.message; this.$notify(this.validationMessages); }
      finally { this.saving = false; }
    },
  },
};
</script>

<style scoped>
.selection-groups { margin-top:1.5rem; min-width:0; }
.selection-groups.is-editing { margin-top:0; }
.selection-groups__head { display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:0.875rem 1.25rem; margin-bottom:0.875rem; }
.selection-groups__add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  width: 100%;
  min-height: 2.25rem;
  margin-top: 0.7rem;
  padding: 0.42rem 1rem;
  border: 1px dashed var(--border);
  border-radius: 6px;
  background: transparent;
  color: var(--ink-secondary);
  font: inherit;
  font-size: 0.875rem;
  cursor: pointer;
  transition: background 0.2s, border-color 0.2s, color 0.2s;
}
.selection-groups__add:hover {
  color: var(--pencil);
  border-color: var(--pencil);
  background: var(--accent-soft);
}
.selection-groups__add:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 3px;
}
.selection-groups h3 { margin: 0 0 0.875rem; font-size: 1.05rem; line-height: 1.5; font-weight: 600; color: var(--ink); }
.selection-groups h4 { margin: 0; font-size: 0.95rem; line-height: 1.5; font-weight: 600; color: var(--ink); }
.selection-groups p { margin: 0.375rem 0 0; font-size: 0.875rem; line-height: 1.6; color: var(--ink-secondary); overflow-wrap: anywhere; }
.selection-groups__form { display: grid; gap: 1.25rem; padding: 1rem; background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius-sm); }
.selection-groups__options { min-width: 0; margin: 0; padding: 0; border: 0; }
.selection-groups__options legend { padding: 0; margin-bottom: 0.75rem; font-size: 0.95rem; font-weight: 600; color: var(--ink); }
.selection-groups__options legend span { margin-left: 0.75rem; font-size: 0.8rem; font-weight: normal; color: var(--ink-secondary); }
.selection-groups__option { display: flex; align-items: center; gap: 0.75rem; padding: 0.75rem 1rem; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); cursor: pointer; }
.selection-groups__option-list { display: grid; grid-template-columns: minmax(0,1fr); gap: 0.7rem; }
.selection-groups__option.is-selected { border-color: var(--pencil); background: var(--accent-soft); }
.selection-groups__option.is-disabled { cursor: default; color: var(--ink-secondary); }
.selection-groups__option input { flex: none; width: 0.95rem; height: 0.95rem; margin: 0; accent-color: var(--pencil); cursor: pointer; }
.selection-groups__option > span { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 0.25rem; }
.selection-groups__option strong { font-size: 0.95rem; line-height: 1.5; font-weight: 600; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.selection-groups__date { display: block; font-size: 0.8rem; line-height: 1.5; color: var(--ink-secondary); white-space: nowrap; overflow-x: auto; }
.selection-groups__settings { display:grid; grid-template-columns:minmax(0,1fr) minmax(15rem,0.9fr); gap:1.25rem; max-width:44rem; }
.selection-groups__requirement { display:flex; gap:0.6rem; min-width:0; }
.selection-groups__requirement > * { min-width:0; }
.selection-groups__requirement > :first-child { flex:0 0 6rem; }
.selection-groups__requirement > :last-child { flex:1; }
.selection-groups__settings > * { min-width:0; }
.selection-groups__deadline { grid-column:1 / -1; max-width:30rem; }
.selection-groups .selection-groups__preview { margin:0; padding:0.75rem 1rem; background:var(--accent-soft); border-radius:var(--radius-sm); color:var(--ink); }
.selection-groups__actions { display:flex; flex-wrap:wrap; gap:0.75rem; }
.selection-groups .base-btn { flex:none; width:auto; white-space:nowrap; }
.selection-groups >>> .base-input::placeholder,
.selection-groups >>> .base-select__label,
.selection-groups >>> .base-select__option,
.selection-groups >>> .drp__placeholder { font-size:0.875rem; }
.selection-groups >>> .date-time-field .drp__field,
.selection-groups >>> .date-time-field .base-input { height:2.25rem; }
.selection-groups .selection-groups__error { color:var(--danger); margin:0; }
.selection-groups__saved { display:flex; flex-direction:column; gap:0.7rem; list-style:none; padding:0; margin:0; }
.selection-groups__saved li { display:flex; align-items:center; justify-content:space-between; gap:1rem; padding:0.8rem 1rem; background:var(--surface); border:1px solid var(--border); border-radius:var(--radius-sm); }
.selection-groups__saved li > div { min-width:0; overflow-wrap:anywhere; }
@media (max-width:48rem) {
  .selection-groups__settings { grid-template-columns:minmax(0,1fr); }
  .selection-groups__deadline { max-width:none; }
}
</style>
