<template>
  <div class="schedule">
    <BaseEmpty v-if="!schedule.length" :text="$t('portal.schedulePanel.empty')" icon="calendar" />
    <template v-else>
      <ol class="schedule__list">
        <li v-for="(s, i) in schedule" :key="i" class="schedule__item">
          <span class="schedule__number" aria-hidden="true">{{ String(i + 1).padStart(2, "0") }}</span>
          <div class="schedule__body">
            <span class="schedule__phase">{{ s.phase }}</span>
            <span class="schedule__date">
              <template v-if="s.date">
                <time :datetime="s.date">{{ s.date }}</time>
                <template v-if="s.endDate && s.endDate !== s.date">
                  <span aria-hidden="true"> — </span>
                  <time :datetime="s.endDate">{{ s.endDate }}</time>
                </template>
              </template>
              <template v-else>{{ $t("portal.schedulePanel.unscheduled") }}</template>
            </span>
          </div>
          <div class="schedule__actions">
            <BaseTag class="schedule__status" :class="`schedule__status--${status(s)}`" variant="chip">
              {{ $t(`portal.schedulePanel.${status(s)}`) }}
            </BaseTag>
            <BaseButton
              v-if="canManage"
              :tone="s.done === true ? 'danger' : 'default'"
              variant="outline"
              size="sm"
              :loading="savingIndex === i"
              :disabled="savingIndex !== null"
              @click="$emit('set-completion', { index: i, done: s.done !== true })"
            >
              {{ $t(s.done === true ? "portal.schedulePanel.undoComplete" : "portal.schedulePanel.markComplete") }}
            </BaseButton>
          </div>
        </li>
      </ol>
    </template>
  </div>
</template>

<script>
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import { scheduleStatus, scheduleToday } from "./schedule-status.js";

export default {
  name: "SchedulePanel",
  components: { BaseEmpty, BaseTag, BaseButton },
  props: {
    schedule: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
    savingIndex: { type: Number, default: null },
  },
  data() {
    return { today: scheduleToday() };
  },
  mounted() {
    this.refreshDate = () => { this.today = scheduleToday(); };
    this.dateTimer = window.setInterval(this.refreshDate, 30000);
    document.addEventListener("visibilitychange", this.refreshDate);
  },
  beforeDestroy() {
    window.clearInterval(this.dateTimer);
    document.removeEventListener("visibilitychange", this.refreshDate);
  },
  methods: {
    status(item) { return scheduleStatus(item, this.today); },
  },
};
</script>

<style scoped>
.schedule__list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  margin: 0;
  padding: 0;
}
.schedule__item {
  display: grid;
  grid-template-columns: 2rem minmax(0, 1fr) auto;
  align-items: center;
  gap: 1rem;
  padding: 0.7rem 1.1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.schedule__number {
  color: var(--ink-secondary);
  font-size: 0.8rem;
  font-variant-numeric: tabular-nums;
}
.schedule__body {
  display: flex;
  flex-direction: column;
  gap: 0.22rem;
  min-width: 0;
}
.schedule__phase {
  color: var(--ink);
  font-size: 0.95rem;
  font-weight: 600;
  overflow-wrap: anywhere;
}
.schedule__date {
  color: var(--ink-secondary);
  font-size: 0.8rem;
  line-height: 1.4;
  font-variant-numeric: tabular-nums;
}
.schedule__date time { white-space: nowrap; }
.schedule__actions { display: flex; align-items: center; gap: 0.9rem; flex-wrap: wrap; }
.schedule__status { white-space: nowrap; }
.schedule__status--ongoing {
  color: var(--pencil);
  border-color: color-mix(in srgb, var(--pencil) 35%, var(--border));
  background: var(--accent-soft);
}
.schedule__status--completed {
  color: var(--ink);
}
@media (max-width: 40rem) {
  .schedule__item { gap: 0.6rem; padding: 0.7rem; grid-template-columns: 1.5rem minmax(0, 1fr); }
  .schedule__actions { grid-column: 2; justify-self: start; }
}
</style>
