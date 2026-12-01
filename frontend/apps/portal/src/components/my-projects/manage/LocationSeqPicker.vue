<!-- 项目地点多选 chips：行程与活动都用「地点下标」引用申报地点。 -->
<template>
  <div class="seq-picker">
    <p v-if="!locations.length" class="seq-picker__empty">
      {{ $t("portal.locationSeqPicker.empty") }}
    </p>
    <div v-else class="seq-picker__chips">
      <button
        v-for="(loc, i) in locations"
        :key="i"
        type="button"
        class="seq-picker__chip"
        :class="{ 'is-active': selected.includes(i) }"
        :aria-pressed="selected.includes(i) ? 'true' : 'false'"
        @click="toggle(i)"
      >
        {{ label(loc, i) }}
      </button>
    </div>
  </div>
</template>

<script>
export default {
  name: "LocationSeqPicker",
  props: {
    locations: { type: Array, default: () => [] },
    value: { type: Array, default: () => [] },
  },
  computed: {
    selected() {
      return Array.isArray(this.value) ? this.value : [];
    },
  },
  methods: {
    label(loc, i) {
      const base = loc.city || loc.province || "";
      return (
        [base, loc.address].filter(Boolean).join(" · ") ||
        this.$t("portal.locationSeqPicker.fallback", { n: i + 1 })
      );
    },
    toggle(i) {
      const next = this.selected.includes(i)
        ? this.selected.filter((v) => v !== i)
        : [...this.selected, i].sort((a, b) => a - b);
      this.$emit("input", next);
    },
  },
};
</script>

<style scoped>
.seq-picker { min-width: 0; }
.seq-picker__empty {
  font-size: 0.8rem;
  opacity: 0.6;
  line-height: 1.5;
}
.seq-picker__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}
.seq-picker__chip {
  max-width: 100%;
  overflow: hidden;
  padding: 0.32rem 0.7rem;
  border: 1px solid var(--border);
  border-radius: 999px;
  background: var(--paper);
  color: var(--ink-secondary);
  font: inherit;
  font-size: 0.8rem;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  transition: border-color 0.18s ease, color 0.18s ease, background 0.18s ease;
}
.seq-picker__chip:hover {
  border-color: var(--pencil);
  color: var(--pencil);
}
.seq-picker__chip.is-active {
  border-color: var(--pencil);
  background: var(--pencil);
  color: var(--on-accent);
}
</style>
