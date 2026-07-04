<!-- 审核记录（模拟）—— 已完成的项目 / 成果审核历史，按类型筛选。只读展示。
     读本地 seed，不连后端。 -->
<template>
  <div class="rec">
    <PaperBackdrop />
    <AdminHeader />
    <main class="rec__main">
      <HeadingSeparator :caption="$t('admin.records.caption')" />
      <h1 class="rec__title">{{ $t("admin.records.title") }}</h1>

      <nav class="rec__filters" role="tablist">
        <button
          v-for="f in filters"
          :key="f.value"
          type="button"
          class="rec__filter"
          :class="{ 'is-active': f.value === filter }"
          @click="filter = f.value"
        >
          {{ f.label }}
        </button>
      </nav>

      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

      <template v-else>
        <BaseEmpty v-if="!shown.length" :text="$t('admin.records.empty')" icon="alert" />
        <ul v-else class="rec__list">
          <li v-for="r in shown" :key="r.id" class="rec__item">
            <div class="rec__main-col">
              <div class="rec__row">
                <span class="rec__kind">{{ kindLabel(r.kind) }}</span>
                <span class="rec__target">{{ r.target }}</span>
                <ReviewStatusTag :status="r.action" />
              </div>
              <p class="rec__note">{{ r.note }}</p>
            </div>
            <div class="rec__meta">
              <span>{{ r.reviewer }}</span>
              <span class="rec__at">{{ r.at }}</span>
            </div>
          </li>
        </ul>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchReviewRecords } from "@shared/data/review.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import AdminHeader from "../../components/shell/AdminHeader.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

const FILTERS = [
  { key: "all", value: "all" },
  { key: "project", value: "project" },
  { key: "outcome", value: "outcome" },
];
const KIND_LABEL_KEYS = { project: "kindProject", outcome: "kindOutcome" };

export default {
  name: "ReviewRecords",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseEmpty,
    BaseLoading,
    AdminHeader,
    ReviewStatusTag,
  },
  data() {
    return { records: [], loading: true, filter: "all" };
  },
  computed: {
    filters() {
      return FILTERS.map((f) => ({
        value: f.value,
        label: this.$t(`admin.records.filters.${f.key}`),
      }));
    },
    shown() {
      if (this.filter === "all") return this.records;
      return this.records.filter((r) => r.kind === this.filter);
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.records = await fetchReviewRecords();
      this.loading = false;
    },
    kindLabel(kind) {
      const key = KIND_LABEL_KEYS[kind];
      return key ? this.$t(`admin.records.${key}`) : kind;
    },
  },
};
</script>

<style scoped>
.rec {
  position: relative;
  min-height: 100%;
}
.rec__main {
  position: relative;
  z-index: 1;
  max-width: 52rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.rec__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.rec__filters {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-top: 1.4rem;
  border-bottom: 1px solid var(--border);
}
.rec__filter {
  font-family: inherit;
  font-size: 0.9rem;
  padding: 0.5rem 0.9rem;
  border: none;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 70%, transparent);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: color 0.2s, border-color 0.2s;
}
.rec__filter:hover {
  color: var(--pencil);
}
.rec__filter.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.rec__list {
  margin-top: 1.4rem;
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  list-style: none;
}
.rec__item {
  display: flex;
  align-items: flex-start;
  gap: 1rem;
  padding: 1rem 0;
  border-bottom: 1px solid var(--border);
}
.rec__main-col {
  margin-right: auto;
}
.rec__row {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  flex-wrap: wrap;
}
.rec__kind {
  font-size: 0.74rem;
  padding: 0.1rem 0.5rem;
  border: 1px solid var(--border);
  border-radius: 2px;
  opacity: 0.7;
}
.rec__target {
  font-size: 1rem;
}
.rec__note {
  font-size: 0.85rem;
  opacity: 0.7;
  margin-top: 0.4rem;
  line-height: 1.6;
}
.rec__meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  font-size: 0.8rem;
  opacity: 0.65;
  white-space: nowrap;
}
.rec__at {
  margin-top: 0.2rem;
  opacity: 0.8;
}
@media (prefers-reduced-motion: reduce) {
  .rec__filter {
    transition: none;
  }
}
</style>
