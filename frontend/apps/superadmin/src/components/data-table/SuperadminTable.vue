<!-- 运维控制台通用只读数据表：列定义 + 行数据，单元格可用同名具名插槽自定义。
     用法：<SuperadminTable :columns="[{key,label,align}]" :rows="rows"><template #status="{ row }">…</template></SuperadminTable> -->
<template>
  <div class="sa-table__wrap">
    <table class="sa-table">
      <thead>
        <tr>
          <th v-for="c in columns" :key="c.key" :class="`is-${c.align || 'left'}`">
            {{ c.label }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(row, i) in rows" :key="row.id || i">
          <td v-for="c in columns" :key="c.key" :class="`is-${c.align || 'left'}`">
            <slot :name="c.key" :row="row">{{ row[c.key] }}</slot>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script>
export default {
  name: "SuperadminTable",
  props: {
    columns: { type: Array, required: true },
    rows: { type: Array, required: true },
  },
};
</script>

<style scoped>
.sa-table__wrap {
  overflow-x: auto;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  box-shadow: 0 1px 3px var(--shadow);
}
.sa-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.88rem;
}
.sa-table th,
.sa-table td {
  padding: 0.7rem 0.8rem;
  text-align: left;
  border-bottom: 1px solid var(--border);
  white-space: nowrap;
}
.sa-table th {
  font-size: 0.8rem;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--ink-secondary);
}
.sa-table td.is-right,
.sa-table th.is-right {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.sa-table thead th {
  background: var(--paper);
}
.sa-table tbody tr:last-child td {
  border-bottom: 0;
}
.sa-table tbody tr:hover {
  background: var(--paper);
}
.sa-table tbody tr {
  transition: background-color 0.18s ease;
}
@media (prefers-reduced-motion: reduce) {
  .sa-table tbody tr {
    transition: none;
  }
}
</style>
