<!-- 日历先选开始日期，再选结束日期；选择更早的日期会重新设置起点。也可直接输入日期。 -->
<template>
  <div ref="root" class="drp">
    <button
      type="button"
      class="drp__field"
      :class="{ 'is-invalid': invalid, 'is-open': open }"
      :aria-expanded="open ? 'true' : 'false'"
      @click="toggle"
    >
      <BaseIcon name="calendar" :size="16" class="drp__field-icon" />
      <span v-if="start" class="drp__value">
        {{ start }}<span class="drp__sep">~</span><span :class="{ 'drp__value--pending': !end }">{{ end || "…" }}</span>
      </span>
      <span v-else class="drp__placeholder">{{ $t("common.dateRange.placeholder") }}</span>
    </button>

    <div v-if="open" class="drp__pop">
      <div class="drp__head">
        <button
          type="button"
          class="drp__nav"
          :aria-label="$t('common.dateRange.prevMonth')"
          @click="shiftMonth(-1)"
        >
          <BaseIcon name="arrow-left" :size="15" />
        </button>
        <input type="month" class="drp__month" :aria-label="monthTitle" :value="`${viewYear}-${String(viewMonth + 1).padStart(2, '0')}`" @change="jumpMonth($event.target.value)" />
        <button
          type="button"
          class="drp__nav"
          :aria-label="$t('common.dateRange.nextMonth')"
          @click="shiftMonth(1)"
        >
          <BaseIcon name="arrow-right" :size="15" />
        </button>
      </div>

      <div class="drp__dates">
        <label>{{ $t("common.dateRange.start") }}<input type="date" :value="start" :max="end || undefined" @change="$emit('change', { start: $event.target.value, end })" /></label>
        <label>{{ $t("common.dateRange.end") }}<input type="date" :value="end" :min="start || undefined" @change="$emit('change', { start, end: $event.target.value })" /></label>
      </div>
      <button type="button" class="drp__clear" @click="clear">{{ $t("common.dateRange.clear") }}</button>
      <div class="drp__week" aria-hidden="true">
        <span v-for="w in weekdays" :key="w">{{ w }}</span>
      </div>

      <div class="drp__grid" @mouseleave="hoverIso = ''">
        <span v-for="n in leadingBlanks" :key="'blank-' + n"></span>
        <button
          v-for="day in days"
          :key="day.iso"
          type="button"
          class="drp__day"
          :class="{
            'is-edge': day.iso === start || day.iso === end,
            'is-inrange': inRange(day.iso),
            'is-today': day.iso === todayIso,
          }"
          @mouseenter="hoverIso = day.iso"
          @click="pick(day.iso)"
        >
          {{ day.num }}
        </button>
      </div>
    </div>
  </div>
</template>

<script>
import BaseIcon from "../BaseIcon.vue";

function toIso(year, monthIndex, day) {
  return (
    year + "-" + String(monthIndex + 1).padStart(2, "0") + "-" + String(day).padStart(2, "0")
  );
}

export default {
  name: "BaseDateRangePicker",
  components: { BaseIcon },
  props: {
    start: { type: String, default: "" },
    end: { type: String, default: "" },
    invalid: { type: Boolean, default: false },
  },
  data() {
    const now = new Date();
    return {
      open: false,
      viewYear: now.getFullYear(),
      viewMonth: now.getMonth(),
      todayIso: toIso(now.getFullYear(), now.getMonth(), now.getDate()),
      hoverIso: "",
    };
  },
  computed: {
    weekdays() {
      return this.$t("common.dateRange.weekdays").split(",");
    },
    monthTitle() {
      const months = this.$t("common.dateRange.months").split(",");
      return this.$t("common.dateRange.monthTitle", {
        year: this.viewYear,
        month: months[this.viewMonth],
      });
    },
    leadingBlanks() {
      // 周一开头的日历列偏移。
      return (new Date(this.viewYear, this.viewMonth, 1).getDay() + 6) % 7;
    },
    days() {
      const count = new Date(this.viewYear, this.viewMonth + 1, 0).getDate();
      const list = [];
      for (let d = 1; d <= count; d += 1) {
        list.push({ num: d, iso: toIso(this.viewYear, this.viewMonth, d) });
      }
      return list;
    },
  },
  beforeDestroy() {
    this.unbind();
  },
  methods: {
    jumpMonth(value) {
      if (!/^\d{4}-\d{2}$/.test(value)) return;
      const [year, month] = value.split("-").map(Number);
      if (year < 1 || month < 1 || month > 12) return;
      this.viewYear = year; this.viewMonth = month - 1;
    },
    clear() {
      this.$emit("change", { start: "", end: "" });
      this.close();
      this.$refs.root.querySelector(".drp__field").focus();
    },
    toggle() {
      if (this.open) {
        this.close();
        return;
      }
      const base = this.start ? new Date(this.start) : new Date();
      if (!Number.isNaN(base.getTime())) {
        this.viewYear = base.getFullYear();
        this.viewMonth = base.getMonth();
      }
      this.open = true;
      document.addEventListener("mousedown", this.onDocDown);
      document.addEventListener("keydown", this.onKeydown);
    },
    close() {
      this.open = false;
      this.hoverIso = "";
      this.unbind();
    },
    unbind() {
      document.removeEventListener("mousedown", this.onDocDown);
      document.removeEventListener("keydown", this.onKeydown);
    },
    onDocDown(event) {
      if (!this.$refs.root.contains(event.target)) this.close();
    },
    onKeydown(event) {
      if (event.key === "Escape") this.close();
    },
    shiftMonth(delta) {
      const next = new Date(this.viewYear, this.viewMonth + delta, 1);
      this.viewYear = next.getFullYear();
      this.viewMonth = next.getMonth();
    },
    // ISO 字符串可直接按字典序比较大小。
    pick(iso) {
      if (!this.start || this.end || iso < this.start) {
        this.$emit("change", { start: iso, end: "" });
        return;
      }
      this.$emit("change", { start: this.start, end: iso });
      this.close();
    },
    inRange(iso) {
      if (this.start && this.end) return iso > this.start && iso < this.end;
      // 只有起点时，跟随悬停预览区间。
      if (this.start && this.hoverIso > this.start) {
        return iso > this.start && iso <= this.hoverIso;
      }
      return false;
    },
  },
};
</script>

<style scoped>
.drp__month { min-width: 0; width: 10rem; border: 0; color: var(--ink); background: var(--surface); font-size: 1rem; }
.drp__dates { display: grid; gap: 0.5rem; margin-block: 0.75rem; }
.drp__dates label { display: flex; align-items: center; justify-content: space-between; gap: 0.5rem; font-size: 0.875rem; }
.drp__dates input { min-width: 0; padding: 0.4rem; background: var(--surface); color: var(--ink); border: 1px solid var(--border); border-radius: var(--radius-sm); font-size: 1rem; }
.drp__clear { margin-bottom: 0.75rem; min-height: 44px; padding: 0.4rem 0.8rem; background: var(--accent-soft); color: var(--pencil); border: 0; border-radius: var(--radius-sm); }

.drp {
  position: relative;
}
.drp__field {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
  width: 100%;
  padding: 0.6rem 0.8rem;
  font-family: inherit;
  font-size: 0.92rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink);
  cursor: pointer;
  transition: border-color 0.18s, box-shadow 0.18s;
}
.drp__field:focus-visible,
.drp__field.is-open {
  outline: none;
  border-color: var(--pencil);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent);
}
.drp__field.is-invalid {
  border-color: var(--danger);
}
.drp__field-icon {
  flex: none;
  opacity: 0.6;
}
.drp__value {
  display: flex;
  flex-wrap: wrap;
  gap: 0.25rem;
  min-width: 0;
  overflow-wrap: anywhere;
}
.drp__value--pending {
  opacity: 0.5;
}
.drp__sep {
  margin: 0 0.3rem;
  opacity: 0.5;
}
.drp__placeholder {
  color: var(--ink-secondary);
}
.drp__pop {
  position: absolute;
  top: calc(100% + 0.4rem);
  left: 0;
  z-index: 30;
  width: min(20rem, calc(100vw - 2rem));
  max-width: 100%;
  padding: 0.6rem 0.7rem 0.7rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  box-shadow: 0 8px 24px color-mix(in srgb, var(--ink) 12%, transparent);
}
.drp__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.5rem;
}
.drp__title {
  font-size: 0.9rem;
  letter-spacing: 0.04em;
}
.drp__nav {
  min-width: 44px;
  min-height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.8rem;
  height: 1.8rem;
  padding: 0;
  border: none;
  border-radius: 4px;
  background: none;
  color: var(--ink);
  opacity: 0.7;
  cursor: pointer;
  transition: opacity 0.18s ease, color 0.18s ease, background 0.18s ease;
}
.drp__nav:hover {
  opacity: 1;
  color: var(--pencil);
  background: var(--accent-soft);
}
.drp__week,
.drp__grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 0.1rem;
}
.drp__week span {
  padding: 0.25rem 0;
  font-size: 0.72rem;
  text-align: center;
  color: var(--ink-secondary);
}
.drp__day {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 2rem;
  padding: 0;
  border: none;
  border-radius: 4px;
  background: none;
  font-family: inherit;
  font-size: 0.82rem;
  color: var(--ink);
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}
.drp__day:hover {
  background: var(--accent-soft);
  color: var(--pencil);
}
.drp__day.is-today {
  box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--pencil) 55%, transparent);
}
.drp__day.is-inrange {
  background: var(--accent-soft);
  color: var(--pencil);
  border-radius: 0;
}
.drp__day.is-edge {
  background: var(--pencil);
  color: var(--on-accent);
}
@media (max-width: 36rem) {
  .drp__pop { position: fixed; inset: auto 1rem 1rem; width: auto; max-width: none; max-height: 70vh; overflow-y: auto; }
}
@media (max-width: 20rem) {
  .drp__head { flex-wrap: wrap; gap: 0.5rem; }
  .drp__month { order: -1; flex: 0 0 100%; width: 100%; }
}
@media (max-width: 24rem) {
  .drp__dates label { flex-direction: column; align-items: stretch; }
  .drp__dates input { width: 100%; }
}
</style>
