<template>
  <div class="schedule">
    <BaseEmpty v-if="!schedule.length" text="暂无行程安排" icon="calendar" />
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
          <span class="schedule__date">{{ s.date }}</span>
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
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
}
.schedule__item {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  padding: 0.8rem 1rem 0.8rem 1.35rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-left: 2px solid var(--border);
  border-radius: 3px;
  position: relative;
}
.schedule__item.is-done {
  border-left-color: var(--pencil);
}
.schedule__dot {
  position: absolute;
  left: -0.43rem;
  width: 0.7rem;
  height: 0.7rem;
  border-radius: 999px;
  background: var(--border);
  border: 2px solid var(--surface);
}
.schedule__item.is-done .schedule__dot {
  background: var(--pencil);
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
