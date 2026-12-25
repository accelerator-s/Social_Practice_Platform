<template>
  <span class="ops-tag" :class="`ops-tag--${status}`"><slot /></span>
</template>

<script>
export default {
  name: "OpsTag",
  props: { status: { type: String, required: true } },
};
</script>

<style scoped>
.ops-tag {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
  min-width: 7em;
  height: 2em;
  padding: 0 0.5em;
  border-radius: 6px;
  font-size: 0.8125rem;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
  vertical-align: middle;
}
.ops-tag:lang(en) { min-width: 10em; }
.ops-tag--allowlisted, .ops-tag--silenced {
  color: var(--ink-secondary);
  background: var(--placeholder);
}
.ops-tag--critical {
  color: var(--on-accent);
  background: var(--danger);
}
.ops-tag--disabled, .ops-tag--firing {
  color: color-mix(in srgb, var(--danger) 82%, var(--ink));
  background: color-mix(in srgb, var(--danger) 10%, var(--surface));
}
.ops-tag--active, .ops-tag--handled, .ops-tag--acknowledged {
  color: color-mix(in srgb, var(--pencil) 85%, var(--ink));
  background: var(--accent-soft);
}
.ops-tag--warning, .ops-tag--pending {
  color: #92420b;
  background: #fff1d6;
}
.ops-tag--info {
  color: #1e56a0;
  background: #e6f1ff;
}
[data-theme="dark"] .ops-tag--warning, [data-theme="dark"] .ops-tag--pending {
  color: #ffca7a;
  background: #49331e;
}
[data-theme="dark"] .ops-tag--info {
  color: #a3d0ff;
  background: #1d3855;
}
</style>
