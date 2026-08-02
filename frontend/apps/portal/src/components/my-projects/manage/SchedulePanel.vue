<template>
  <div class="schedule">
    <BaseEmpty v-if="!schedule.length" :text="$t('portal.schedulePanel.empty')" icon="calendar" />
    <ol v-else class="schedule__list">
      <li
        v-for="(s, i) in schedule"
        :key="i"
        class="schedule__item"
        :class="{ 'is-done': s.done }"
      >
        <span class="schedule__dot" aria-hidden="true"></span>
        <div class="schedule__body">
          <span class="schedule__phase">{{ s.phase }}</span>
          <span class="schedule__date">{{ s.date }}<template v-if="s.endDate"> ~ {{ s.endDate }}</template></span>
        </div>
        <StatusTag :status="s.done ? 'completed' : 'ongoing'" />
      </li>
    </ol>
  </div>
</template>

<script>
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import StatusTag from "../shell/StatusTag.vue";

export default {
  name: "SchedulePanel",
  components: { BaseEmpty, StatusTag },
  props: {
    schedule: { type: Array, default: () => [] },
  },
};
</script>

<style scoped>
.schedule__list {
  --schedule-line: color-mix(in srgb, var(--pencil) 72%, var(--border));
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  position: relative;
  padding-left: 0.02rem;
  isolation: isolate;
}
.schedule__list::before {
  content: "";
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 2px;
  border-radius: 999px;
  background: var(--schedule-line);
  z-index: 2;
}
.schedule__item {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  padding: 0.8rem 1rem 0.8rem 1.55rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-left-color: transparent;
  border-radius: var(--radius-sm);
  position: relative;
  margin-left: 0;
  z-index: 1;
}
.schedule__dot {
  position: absolute;
  left: 0;
  top: 50%;
  transform: translate(-50%, -50%);
  width: 0.7rem;
  height: 0.7rem;
  border-radius: 999px;
  background: var(--border);
  border: 2px solid var(--surface);
  z-index: 3;
}
.schedule__item.is-done .schedule__dot {
  background: var(--schedule-line);
}
.schedule__body {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.schedule__phase {
  font-size: 0.95rem;
}
.schedule__date {
  font-size: 0.78rem;
  opacity: 0.55;
}
</style>
