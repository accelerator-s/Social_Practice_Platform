<!-- 公开成果库（模拟）—— 全部已发布成果的列表，支持类型筛选与分页。
     成果读本地 seed JSON（demo 数据），非真实后端。 -->
<template>
  <div class="pub-results">
    <PaperBackdrop />
    <main class="pub-results__main">
      <HeadingSeparator caption="RESULTS · 成果库" />
      <h1 class="pub-results__title">公开成果库</h1>
      <p class="pub-results__note">展示各项目已公开的实践成果（模拟数据）。</p>

      <div class="pub-results__filters" role="tablist">
        <button
          v-for="f in filters"
          :key="f.value"
          type="button"
          class="pub-results__filter"
          :class="{ 'is-active': f.value === type }"
          @click="setType(f.value)"
        >
          {{ f.label }}
        </button>
      </div>

      <BaseLoading v-if="loading" text="加载中…" />

      <BaseEmpty v-else-if="!filtered.length" text="暂无成果" icon="image" />

      <template v-else>
        <BaseGrid min="15rem" max-width="60rem">
          <ResultGalleryCard v-for="r in pageItems" :key="r.id" :result="r" />
        </BaseGrid>
        <BasePagination
          :page="page"
          :total="filtered.length"
          :page-size="pageSize"
          @change="page = $event"
        />
      </template>
    </main>
  </div>
</template>

<script>
import { fetchAllResults } from "@shared/data/api.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BasePagination from "@shared/components/ui/BasePagination.vue";
import ResultGalleryCard from "../../components/results/ResultGalleryCard.vue";

const FILTERS = [
  { label: "全部", value: "all" },
  { label: "图片", value: "image" },
  { label: "视频", value: "video" },
  { label: "文章", value: "article" },
];

export default {
  name: "PublicResults",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseGrid,
    BaseEmpty,
    BaseLoading,
    BasePagination,
    ResultGalleryCard,
  },
  data() {
    return { results: [], loading: true, type: "all", page: 1, pageSize: 6, filters: FILTERS };
  },
  computed: {
    filtered() {
      return this.type === "all"
        ? this.results
        : this.results.filter((r) => r.type === this.type);
    },
    pageItems() {
      const start = (this.page - 1) * this.pageSize;
      return this.filtered.slice(start, start + this.pageSize);
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.results = await fetchAllResults();
      this.loading = false;
    },
    setType(value) {
      this.type = value;
      this.page = 1;
    },
  },
};
</script>

<style scoped>
.pub-results {
  position: relative;
  min-height: 100%;
}
.pub-results__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
}
.pub-results__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.pub-results__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.pub-results__filters {
  margin-top: 1.8rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
}
.pub-results__filter {
  font-family: inherit;
  font-size: 0.85rem;
  padding: 0.4rem 1rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 18%, transparent);
  border-radius: 999px;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
  cursor: pointer;
  transition: background 0.2s, color 0.2s, border-color 0.2s;
}
.pub-results__filter:hover {
  border-color: var(--pencil);
  color: var(--pencil);
}
.pub-results__filter.is-active {
  background: var(--pencil);
  color: var(--on-accent);
  border-color: var(--pencil);
}
@media (prefers-reduced-motion: reduce) {
  .pub-results__filter {
    transition: none;
  }
}
</style>
