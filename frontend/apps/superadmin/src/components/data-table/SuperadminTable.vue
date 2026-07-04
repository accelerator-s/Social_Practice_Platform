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
  /* 宽表横向滚动条同样走主题色，与控制台其余滚动条一致。 */
  scrollbar-width: thin;
  scrollbar-color: color-mix(in srgb, var(--pencil) 45%, transparent) transparent;
}
.sa-table__wrap::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}
.sa-table__wrap::-webkit-scrollbar-track {
  background: transparent;
}
.sa-table__wrap::-webkit-scrollbar-thumb {
  background: color-mix(in srgb, var(--pencil) 40%, transparent);
  border-radius: 999px;
  border: 2px solid transparent;
  background-clip: padding-box;
}
.sa-table__wrap::-webkit-scrollbar-thumb:hover {
  background: color-mix(in srgb, var(--pencil) 65%, transparent);
  background-clip: padding-box;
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
  font-size: 0.74rem;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  opacity: 0.55;
  font-weight: normal;
}
.sa-table td.is-right,
.sa-table th.is-right {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.sa-table tbody tr:hover {
  background: color-mix(in srgb, var(--border) 40%, transparent);
}
</style>
