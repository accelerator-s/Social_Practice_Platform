<!-- 日期弹层里的年月面板：按界面语言显示月份，不依赖浏览器原生 month 控件的语言。 -->
<template>
  <div class="month-picker">
    <div class="month-picker__head">
      <button type="button" class="month-picker__nav" :aria-label="$t('common.dateRange.prevYear')" @click="year -= 1">
        <BaseIcon name="arrow-left" :size="15" />
      </button>
      <strong class="month-picker__year">{{ $t("common.dateRange.yearTitle", { year }) }}</strong>
      <button type="button" class="month-picker__nav" :aria-label="$t('common.dateRange.nextYear')" @click="year += 1">
        <BaseIcon name="arrow-right" :size="15" />
      </button>
    </div>
    <div class="month-picker__grid">
      <button
        v-for="(label, index) in monthLabels"
        :key="index"
        type="button"
        class="month-picker__month"
        :class="{ 'is-active': year === value.year && index === value.month, 'is-current': year === today.year && index === today.month }"
        :aria-pressed="year === value.year && index === value.month ? 'true' : 'false'"
        @click="$emit('select', { year, month: index })"
      >
        {{ label }}
      </button>
    </div>
  </div>
</template>

<script>
import BaseIcon from "../../BaseIcon.vue";

export default {
  name: "MonthPicker",
  components: { BaseIcon },
  props: {
    // { year, month }，month 从 0 开始。
    value: { type: Object, required: true },
  },
  data() {
    const now = new Date();
    return { year: this.value.year, today: { year: now.getFullYear(), month: now.getMonth() } };
  },
  computed: {
    monthLabels() {
      return this.$t("common.dateRange.monthsShort").split(",");
    },
  },
};
</script>

<style scoped>
.month-picker__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.5rem;
}
.month-picker__year { font-size: 0.95rem; color: var(--ink); }
.month-picker__nav {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 2.25rem;
  min-height: 2.25rem;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink-secondary);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}
.month-picker__nav:hover { background: var(--accent-soft); color: var(--pencil); }
.month-picker__grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0.4rem;
}
.month-picker__month {
  min-height: 2.5rem;
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 0.875rem;
  cursor: pointer;
  transition: background 0.18s ease, border-color 0.18s ease, color 0.18s ease;
}
.month-picker__month:hover { background: var(--accent-soft); color: var(--pencil); }
.month-picker__month.is-current { border-color: var(--border); }
.month-picker__month.is-active {
  background: var(--pencil);
  border-color: var(--pencil);
  color: var(--on-accent);
}
.month-picker__month:focus-visible,
.month-picker__nav:focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
</style>
