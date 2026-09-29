<!-- 页内筛选选项卡：下划线高亮，配合 v-model 使用。
     用法：<BaseTabs v-model="filter" :items="[{ label, value }]" /> -->
<template>
  <nav class="base-tabs" role="tablist">
    <button
      v-for="item in items"
      :key="item.value"
      type="button"
      class="base-tabs__tab"
      role="tab"
      :aria-selected="item.value === value ? 'true' : 'false'"
      :class="{ 'is-active': item.value === value }"
      @click="$emit('input', item.value)"
    >
      {{ item.label }}
    </button>
  </nav>
</template>

<script>
export default {
  name: "BaseTabs",
  props: {
    items: { type: Array, required: true },
    value: { type: [String, Number], default: "" },
  },
};
</script>

<style scoped>
.base-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  border-bottom: 1px solid var(--border);
}
.base-tabs__tab {
  font-family: inherit;
  font-size: 0.9rem;
  padding: 0.5rem 0.9rem;
  border: none;
  background: transparent;
  color: var(--ink-secondary);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: color 0.2s, border-color 0.2s, background-color 0.16s ease;
}
.base-tabs__tab:hover {
  color: var(--pencil);
}
.base-tabs__tab:active {
  background: var(--accent-soft);
}
.base-tabs__tab:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: -3px;
}
.base-tabs__tab.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
</style>
