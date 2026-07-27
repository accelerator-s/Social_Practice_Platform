<template>
  <span class="base-tag" :class="`base-tag--${variant}`" :style="tagStyle">
    <slot />
  </span>
</template>

<script>
export default {
  name: "BaseTag",
  props: {
    variant: {
      type: String,
      default: "surface",
      validator: (v) => ["surface", "solid", "chip"].includes(v),
    },
    color: { type: String, default: "" },
  },
  computed: {
    tagStyle() {
      return this.variant === "surface" && this.color
        ? { borderLeft: `3px solid ${this.color}` }
        : {};
    },
  },
};
</script>

<style scoped>
.base-tag {
  display: inline-block;
  font-size: 0.75rem;
}
.base-tag--surface {
  background: var(--surface);
  border: 1px solid var(--border);
  color: var(--ink);
  padding: 0.2rem 0.6rem;
  border-radius: 6px;
}
.base-tag--solid {
  font-size: 0.7rem;
  letter-spacing: 0.04em;
  background: var(--ink);
  color: var(--paper);
  padding: 0.15rem 0.5rem;
  border-radius: 6px;
}
.base-tag--chip {
  padding: 0.38rem 0.58rem;
  border: 1px solid var(--border);
  border-radius: 999px;
  font-size: 0.76rem;
  color: var(--ink-secondary);
}
</style>
