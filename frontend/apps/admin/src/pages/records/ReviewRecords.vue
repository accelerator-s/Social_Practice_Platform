<!-- 审核记录：已完成的项目 / 成果审核历史，按类型筛选。只读展示。 -->
<template>
  <div class="rec__main">
      <HeadingSeparator :caption="$t('admin.records.caption')" />
      <h1 class="rec__title">{{ $t("admin.records.title") }}</h1>

      <BaseTabs v-model="filter" :items="filters" class="rec__tabs" />

      <ReviewListTools v-model="search" :placeholder="$t('admin.common.recordSearch')" :count="shown.length" :loading="loading" @refresh="load" />
      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />
      <ReviewLoadError v-else-if="loadError" :message="loadError" @retry="load" />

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
              <p class="rec__note">{{ r.note || $t("admin.common.noNote") }}</p>
            </div>
            <div class="rec__meta">
              <span>{{ r.reviewer }}</span>
              <span class="rec__at">{{ r.at }}</span>
            </div>
          </li>
        </ul>
      </template>
  </div>
</template>

<script>
import ReviewListTools from "../../components/review/ReviewListTools.vue";
import ReviewLoadError from "../../components/review/ReviewLoadError.vue";
import { fetchReviewRecords } from "@shared/data/review.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseTabs from "@shared/components/ui/BaseTabs.vue";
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
    ReviewListTools,
    ReviewLoadError,
    HeadingSeparator,
    BaseEmpty,
    BaseLoading,
    BaseTabs,
    ReviewStatusTag,
  },
  data() {
    return { records: [], search: "", loadError: "", loading: true, filter: "all" };
  },
  computed: {
    filters() {
      return FILTERS.map((f) => ({
        value: f.value,
        label: this.$t(`admin.records.filters.${f.key}`),
      }));
    },
    shown() {
      const query = this.search.trim().toLocaleLowerCase();
      return this.records.filter((r) =>
        (this.filter === "all" || r.kind === this.filter) &&
        [r.target, r.reviewer, r.note].some((value) => String(value || "").toLocaleLowerCase().includes(query))
      );
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.loadError = "";
      try {
        this.records = await fetchReviewRecords();
      } catch (e) {
        this.loadError = e.message || this.$t("admin.common.loadFailed");
      } finally {
        this.loading = false;
      }
    },
    kindLabel(kind) {
      const key = KIND_LABEL_KEYS[kind];
      return key ? this.$t(`admin.records.${key}`) : kind;
    },
  },
};
</script>

<style scoped>
.rec__main {
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.rec__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.rec__tabs {
  margin-top: 1.4rem;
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
@media (max-width: 36rem) {
  .rec__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .rec__item {
    flex-direction: column;
    gap: 0.6rem;
  }
  .rec__main-col {
    margin-right: 0;
  }
  .rec__meta {
    align-items: flex-start;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 0.6rem;
    white-space: normal;
  }
  .rec__at {
    margin-top: 0;
  }
}
</style>
