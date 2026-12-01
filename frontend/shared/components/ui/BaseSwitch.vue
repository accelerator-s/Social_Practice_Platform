<template>
  <button
    type="button"
    class="base-switch"
    :class="{ 'is-checked': checked }"
    role="switch"
    :aria-checked="checked ? 'true' : 'false'"
    :aria-label="label"
    :disabled="disabled"
    @click="$emit('change', !checked)"
  >
    <span class="base-switch__thumb" aria-hidden="true" />
  </button>
</template>

<script>
export default {
  name: "BaseSwitch",
  props: {
    checked: { type: Boolean, default: false },
    disabled: { type: Boolean, default: false },
    label: { type: String, required: true },
  },
};
</script>

<style scoped>
.base-switch {
  position: relative;
  flex: 0 0 auto;
  width: 2.75rem;
  height: 1.5rem;
  padding: 0;
  border: 1px solid color-mix(in srgb, var(--ink) 22%, var(--border));
  border-radius: 999px;
  background: color-mix(in srgb, var(--ink) 10%, var(--surface));
  cursor: pointer;
  transition: background-color 0.18s, border-color 0.18s;
}
.base-switch__thumb {
  position: absolute;
  top: 0.1875rem;
  left: 0.1875rem;
  width: 1rem;
  height: 1rem;
  border-radius: 50%;
  background: var(--surface);
  box-shadow: 0 1px 3px var(--shadow);
  transition: transform 0.18s;
}
.base-switch:not(:disabled):active .base-switch__thumb {
  transform: scale(0.88);
}
.base-switch.is-checked {
  border-color: var(--pencil);
  background: var(--pencil);
}
.base-switch.is-checked .base-switch__thumb {
  transform: translateX(1.25rem);
}
.base-switch.is-checked:not(:disabled):active .base-switch__thumb {
  transform: translateX(1.25rem) scale(0.88);
}
.base-switch:disabled {
  cursor: default;
  opacity: 0.58;
}
.base-switch:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}
</style>
