<!-- 行程 / 进度面板（模拟）—— 展示项目阶段排期与完成状态。只读展示。 -->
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
  gap: 0.2rem;
}
.schedule__item {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  padding: 0.8rem 0;
  border-left: 2px solid var(--border);
  padding-left: 1.2rem;
  position: relative;
}
.schedule__dot {
  position: absolute;
  left: -0.41rem;
  width: 0.7rem;
  height: 0.7rem;
  border-radius: 999px;
  background: var(--border);
  border: 2px solid var(--paper);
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
