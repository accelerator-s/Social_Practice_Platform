<!-- 起止日期共用日历，弹层根据视口空间自动选择展开方向。 -->
<template>
  <div ref="root" class="drp">
    <button
      type="button"
      class="drp__field"
      :id="inputId || undefined"
      :class="{ 'is-invalid': invalid, 'is-open': open }"
      :aria-expanded="open ? 'true' : 'false'"
      @click="toggle"
    >
      <BaseIcon name="calendar" :size="16" class="drp__field-icon" />
      <span v-if="start" class="drp__value">
        {{ start }}<template v-if="end !== start"><span class="drp__sep">~</span><span :class="{ 'drp__value--pending': !end }">{{ end || "…" }}</span></template>
      </span>
      <span v-else class="drp__placeholder">{{ $t(single ? "common.dateRange.single" : "common.dateRange.placeholder") }}</span>
    </button>

    <div v-if="open" ref="popover" class="drp__pop" :style="popoverStyle">
      <div class="drp__head">
        <button
          type="button"
          class="drp__nav"
          :class="{ 'is-hidden': choosingMonth }"
          :aria-label="$t('common.dateRange.prevMonth')"
          @click="shiftMonth(-1)"
        >
          <BaseIcon name="arrow-left" :size="15" />
        </button>
        <button
          type="button"
          class="drp__month"
          :aria-expanded="choosingMonth ? 'true' : 'false'"
          @click="choosingMonth = !choosingMonth"
        >
          {{ monthTitle }}
          <BaseIcon name="chevron-down" :size="14" class="drp__month-caret" :class="{ 'is-open': choosingMonth }" />
        </button>
        <button
          type="button"
          class="drp__nav"
          :class="{ 'is-hidden': choosingMonth }"
          :aria-label="$t('common.dateRange.nextMonth')"
          @click="shiftMonth(1)"
        >
          <BaseIcon name="arrow-right" :size="15" />
        </button>
      </div>

      <MonthPicker
        v-if="choosingMonth"
        class="drp__months"
        :value="{ year: viewYear, month: viewMonth }"
        @select="pickMonth"
      />
      <template v-else>
      <div v-if="!single" class="drp__dates">
        <button type="button" class="drp__boundary" :class="{ 'is-active': boundary === 'start' }" :aria-pressed="boundary === 'start'" @click="selectBoundary('start')">
          <span>{{ $t("common.dateRange.start") }}</span>
          <strong>{{ start || "—" }}</strong>
        </button>
        <button type="button" class="drp__boundary" :class="{ 'is-active': boundary === 'end' }" :aria-pressed="boundary === 'end'" @click="selectBoundary('end')">
          <span>{{ $t("common.dateRange.end") }}</span>
          <strong>{{ end || "—" }}</strong>
        </button>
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
          :disabled="isDateDisabled(day.iso)"
          @mouseenter="hoverIso = day.iso"
          @click="pick(day.iso)"
        >
          {{ day.num }}
        </button>
      </div>
      </template>
    </div>
  </div>
</template>

<script>
import BaseIcon from "../BaseIcon.vue";
import MonthPicker from "./date/MonthPicker.vue";

function toIso(year, monthIndex, day) {
  return (
    year + "-" + String(monthIndex + 1).padStart(2, "0") + "-" + String(day).padStart(2, "0")
  );
}

export default {
  name: "BaseDateRangePicker",
  components: { BaseIcon, MonthPicker },
  props: {
    inputId: { type: String, default: "" },
    single: { type: Boolean, default: false },
    allowedRanges: { type: Array, default: null },
    start: { type: String, default: "" },
    end: { type: String, default: "" },
    invalid: { type: Boolean, default: false },
  },
  data() {
    const now = new Date();
    return {
      open: false,
      boundary: "start",
      popoverStyle: { visibility: "hidden" },
      viewYear: now.getFullYear(),
      viewMonth: now.getMonth(),
      todayIso: toIso(now.getFullYear(), now.getMonth(), now.getDate()),
      hoverIso: "",
      choosingMonth: false,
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
  watch: {
    days() { if (this.open) this.$nextTick(this.positionPopover); },
  },
  beforeDestroy() {
    this.unbind();
    if (this.$refs.popover) this.$refs.popover.remove();
  },
  methods: {
    isDateDisabled(iso) {
      if (this.boundary === "end" && this.start && iso < this.start) return true;
      if (this.allowedRanges === null) return false;
      const start = this.boundary === "end" && this.start ? this.start : iso;
      return !this.allowedRanges.some((range) => range.date && range.date <= start && iso <= (range.endDate || range.date));
    },
    selectBoundary(boundary) {
      this.boundary = boundary;
      this.hoverIso = "";
      const value = this[boundary];
      if (value) this.jumpMonth(value.slice(0, 7));
    },
    positionPopover() {
      const popover = this.$refs.popover;
      if (!this.open || !popover) return;
      const rect = this.$refs.root.getBoundingClientRect();
      const viewport = window.visualViewport;
      const leftEdge = (viewport ? viewport.offsetLeft : 0) + 16;
      const viewportTop = viewport ? viewport.offsetTop : 0;
      const viewportHeight = viewport ? viewport.height : window.innerHeight;
      const width = (viewport ? viewport.width : window.innerWidth) - 32;
      const bottomEdge = viewportTop + viewportHeight - 16;
      const navigation = document.querySelector(".base-topbar");
      const navigationRect = navigation && navigation.getBoundingClientRect();
      const navigationBottom = navigationRect && navigationRect.height > 0
        ? Math.max(viewportTop, navigationRect.bottom) : viewportTop;
      // Keep clear of the navigation; only tighten the gap on short screens.
      const topGap = bottomEdge - navigationBottom - 24 >= 280 ? 24 : 8;
      const topEdge = Math.min(navigationBottom + topGap, bottomEdge - 1);
      const below = Math.max(0, bottomEdge - rect.bottom - 8);
      const above = Math.max(0, rect.top - topEdge - 8);
      const desiredHeight = popover.scrollHeight + 2;
      const upwards = below < desiredHeight && above > below;
      const availableHeight = Math.max(0, bottomEdge - topEdge);
      // Very short viewports use the available height with internal scrolling.
      const height = Math.min(desiredHeight, availableHeight);
      const top = Math.max(topEdge, Math.min(upwards ? rect.top - height - 8 : rect.bottom + 8, bottomEdge - height));
      const popoverWidth = Math.min(320, Math.max(0, width));
      this.popoverStyle = {
        top: `${top}px`,
        left: `${Math.max(leftEdge, Math.min(rect.left, leftEdge + width - popoverWidth))}px`,
        width: `${popoverWidth}px`,
        maxHeight: `${availableHeight}px`,
      };
    },
    pickMonth({ year, month }) {
      this.viewYear = year;
      this.viewMonth = month;
      this.choosingMonth = false;
    },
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
      const initialDate = this.start || (this.allowedRanges && this.allowedRanges.find((range) => range.date)?.date);
      const base = initialDate ? new Date(`${initialDate}T00:00:00`) : new Date();
      if (!Number.isNaN(base.getTime())) {
        this.viewYear = base.getFullYear();
        this.viewMonth = base.getMonth();
      }
      this.boundary = this.start && !this.end ? "end" : "start";
      this.popoverStyle = { visibility: "hidden" };
      this.open = true;
      this.$nextTick(() => {
        if (!this.open || !this.$refs.popover) return;
        document.body.appendChild(this.$refs.popover);
        this.positionPopover();
      });
      window.addEventListener("resize", this.positionPopover);
      window.addEventListener("scroll", this.positionPopover, true);
      if (window.visualViewport) {
        window.visualViewport.addEventListener("resize", this.positionPopover);
        window.visualViewport.addEventListener("scroll", this.positionPopover);
      }
      document.addEventListener("mousedown", this.onDocDown);
      document.addEventListener("keydown", this.onKeydown);
    },
    close() {
      this.open = false;
      this.choosingMonth = false;
      this.hoverIso = "";
      this.unbind();
    },
    unbind() {
      window.removeEventListener("resize", this.positionPopover);
      window.removeEventListener("scroll", this.positionPopover, true);
      if (window.visualViewport) {
        window.visualViewport.removeEventListener("resize", this.positionPopover);
        window.visualViewport.removeEventListener("scroll", this.positionPopover);
      }
      document.removeEventListener("mousedown", this.onDocDown);
      document.removeEventListener("keydown", this.onKeydown);
    },
    onDocDown(event) {
      if (!this.$refs.root.contains(event.target) && !this.$refs.popover?.contains(event.target)) this.close();
    },
    onKeydown(event) {
      if (event.key === "Escape") {
        this.close();
        this.$refs.root.querySelector(".drp__field").focus();
      }
    },
    shiftMonth(delta) {
      const next = new Date(this.viewYear, this.viewMonth + delta, 1);
      this.viewYear = next.getFullYear();
      this.viewMonth = next.getMonth();
    },
    // ISO 字符串可直接按字典序比较大小。
    pick(iso) {
      if (this.isDateDisabled(iso)) return;
      if (this.single) { this.$emit("change", { start: iso, end: iso }); this.close(); return; }
      if (this.boundary === "start" || !this.start) {
        const keepEnd = this.end && this.end >= iso && (this.allowedRanges === null ||
          this.allowedRanges.some((range) => range.date && range.date <= iso && this.end <= (range.endDate || range.date)));
        this.$emit("change", { start: iso, end: keepEnd ? this.end : "" });
        this.boundary = "end";
        return;
      }
      if (iso < this.start) return;
      this.$emit("change", { start: this.start, end: iso });
      this.close();
      this.$refs.root.querySelector(".drp__field").focus();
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
.drp__month {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  min-height: 2.25rem;
  padding: 0.3rem 0.75rem;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}
/* 年月面板打开时只留年份翻页，月份箭头让位但保持占位，标题不跳动。 */
.drp__nav.is-hidden { visibility: hidden; }
.drp__month:hover { background: var(--accent-soft); color: var(--pencil); }
.drp__month:focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
.drp__month-caret { transition: transform 0.18s ease; }
.drp__month-caret.is-open { transform: rotate(180deg); }
.drp__months { margin-top: 0.25rem; }
.drp__dates { display: grid; grid-template-columns: 1fr 1fr; gap: 0.5rem; margin-block: 0.75rem; }
.drp__boundary {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.35rem;
  min-width: 0;
  padding: 0.6rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink-secondary);
  font: inherit;
  font-size: 0.8rem;
  cursor: pointer;
}
.drp__boundary strong { color: var(--ink); font-size: 0.85rem; font-weight: 500; font-variant-numeric: tabular-nums; }
.drp__boundary.is-active { border-color: var(--pencil); background: var(--accent-soft); }
.drp__boundary:focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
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
  position: fixed;
  z-index: 300;
  box-sizing: border-box;
  overflow-y: auto;
  overscroll-behavior: contain;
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
.drp__day:disabled { color: var(--ink-secondary); opacity: 0.35; cursor: default; }
.drp__day:not(:disabled):hover {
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
@media (max-width: 20rem) {
  .drp__head { flex-wrap: wrap; gap: 0.5rem; }
}
</style>
