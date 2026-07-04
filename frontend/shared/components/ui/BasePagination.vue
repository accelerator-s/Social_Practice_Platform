<!-- 分页器 —— 纯展示，由调用方计算切片。新增组件（现无）。
     用法：<BasePagination :page="p" :total="n" :page-size="12" @change="p=$event" />
     上/下页用 outline 按钮 + 箭头图标；页码用 chip，当前页 pencil 实底。 -->
<template>
  <nav v-if="pageCount > 1" class="base-pagination" :aria-label="$t('common.pagination.label')">
    <BaseButton
      variant="outline"
      size="sm"
      :disabled="page <= 1"
      @click="go(page - 1)"
    >
      <BaseIcon name="arrow-left" :size="16" />
    </BaseButton>

    <button
      v-for="p in pages"
      :key="p.key"
      type="button"
      class="base-pagination__page"
      :class="{ 'is-current': p.num === page, 'is-gap': p.gap }"
      :disabled="p.gap"
      @click="!p.gap && go(p.num)"
    >
      {{ p.gap ? "…" : p.num }}
    </button>

    <BaseButton
      variant="outline"
      size="sm"
      :disabled="page >= pageCount"
      @click="go(page + 1)"
    >
      <BaseIcon name="arrow-right" :size="16" />
    </BaseButton>
  </nav>
</template>

<script>
import BaseButton from "./BaseButton.vue";
import BaseIcon from "./BaseIcon.vue";

export default {
  name: "BasePagination",
  components: { BaseButton, BaseIcon },
  props: {
    page: { type: Number, required: true },
    total: { type: Number, required: true },
    pageSize: { type: Number, default: 12 },
  },
  computed: {
    pageCount() {
      return Math.max(1, Math.ceil(this.total / this.pageSize));
    },
    // 生成页码序列，超过 7 页时用 … 折叠中间段。
    pages() {
      const count = this.pageCount;
      const cur = this.page;
      const out = [];
      const push = (num, gap = false) =>
        out.push({ num, gap, key: gap ? `gap-${out.length}` : `p-${num}` });
      if (count <= 7) {
        for (let i = 1; i <= count; i++) push(i);
        return out;
      }
      push(1);
      if (cur > 3) push(0, true);
      const start = Math.max(2, cur - 1);
      const end = Math.min(count - 1, cur + 1);
      for (let i = start; i <= end; i++) push(i);
      if (cur < count - 2) push(0, true);
      push(count);
      return out;
    },
  },
  methods: {
    go(num) {
      if (num >= 1 && num <= this.pageCount && num !== this.page) {
        this.$emit("change", num);
      }
    },
  },
};
</script>

<style scoped>
.base-pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.4rem;
  flex-wrap: wrap;
  margin-top: 2.4rem;
}
.base-pagination__page {
  min-width: 2rem;
  height: 2rem;
  padding: 0 0.5rem;
  font-family: inherit;
  font-size: 0.85rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 18%, transparent);
  border-radius: 999px;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
  cursor: pointer;
  transition: background 0.2s, color 0.2s, border-color 0.2s;
}
.base-pagination__page:not(.is-current):not(.is-gap):hover {
  border-color: var(--pencil);
  color: var(--pencil);
}
.base-pagination__page.is-current {
  background: var(--pencil);
  color: var(--on-accent);
  border-color: var(--pencil);
}
.base-pagination__page.is-gap {
  border-color: transparent;
  cursor: default;
}
@media (prefers-reduced-motion: reduce) {
  .base-pagination__page {
    transition: none;
  }
}
</style>
