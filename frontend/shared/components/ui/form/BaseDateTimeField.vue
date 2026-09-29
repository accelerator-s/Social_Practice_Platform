<template>
  <fieldset class="date-time-field" :disabled="disabled">
    <BaseDateRangePicker single :input-id="inputId" :start="date" :end="date" @change="changeDate($event.start)" />
    <BaseTimePicker :disabled="disabled" :value="time" :aria-label="$t('portal.activityRules.time')" @input="changeTime" />
  </fieldset>
</template>
<script>
import BaseDateRangePicker from './BaseDateRangePicker.vue';
import BaseTimePicker from './BaseTimePicker.vue';
export default {
  components: { BaseDateRangePicker, BaseTimePicker },
  props: { value: { type: String, default: '' }, inputId: { type: String, default: '' }, disabled: Boolean },
  data() { return { draftTime: '18:00' }; },
  computed: {
    date() { return (this.value || '').split('T')[0]; },
    time() { return (this.value || '').split('T')[1]?.slice(0, 5) || this.draftTime; },
  },
  methods: {
    changeDate(date) { this.$emit('input', date ? `${date}T${this.time}` : ''); },
    changeTime(time) { this.draftTime = time; if (this.date) this.$emit('input', time ? `${this.date}T${time}` : ''); },
  },
};
</script>
<style scoped>
.date-time-field { display:grid; grid-template-columns:minmax(0,1fr) 7.5rem; gap:0.75rem; min-width:0; margin:0; padding:0; border:0; }
.date-time-field >>> .drp__field, .date-time-field >>> .time-picker__trigger { height:2.25rem; }
.date-time-field > .time-picker { width:7.5rem; max-width:100%; }
@media(max-width:24rem) { .date-time-field { grid-template-columns:minmax(0,1fr); } }
</style>
