<!-- 成果审核列表（模拟）—— 待审 / 已审成果，按状态筛选。点击进入详情审核。
     读本地 seed，不连后端。 -->
<template>
  <div class="orl">
    <PaperBackdrop />
    <AdminHeader />
    <main class="orl__main">
      <HeadingSeparator :caption="$t('admin.outcomeReview.caption')" />
      <h1 class="orl__title">{{ $t("admin.outcomeReview.title") }}</h1>

      <nav class="orl__filters" role="tablist">
        <button
          v-for="f in filters"
          :key="f.value"
          type="button"
          class="orl__filter"
          :class="{ 'is-active': f.value === filter }"
          @click="filter = f.value"
        >
          {{ f.label }}
        </button>
      </nav>

      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

      <template v-else>
        <BaseEmpty v-if="!shown.length" :text="$t('admin.outcomeReview.empty')" icon="alert" />
        <BaseGrid v-else min="16rem" gap="1.2rem">
          <BaseCard
            v-for="o in shown"
            :key="o.id"
            pad="none"
            radius="4px"
            interactive
            @click.native="open(o)"
          >
            <div class="orl__cover" :style="coverStyle(o)"></div>
            <div class="orl__body">
              <div class="orl__row">
                <span class="orl__name">{{ o.title }}</span>
                <ReviewStatusTag :status="o.status" />
              </div>
              <p class="orl__sub">{{ o.project }} · {{ o.submittedBy }}</p>
            </div>
          </BaseCard>
        </BaseGrid>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchOutcomeReviews } from "@shared/data/review.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import AdminHeader from "../../components/shell/AdminHeader.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

const FILTERS = [
  { key: "all", value: "all" },
  { key: "pending", value: "pending" },
  { key: "approved", value: "approved" },
  { key: "rejected", value: "rejected" },
];

export default {
  name: "OutcomeReviewList",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseEmpty,
    BaseLoading,
    AdminHeader,
    ReviewStatusTag,
  },
  data() {
    return { outcomes: [], loading: true, filter: "pending" };
  },
  computed: {
    filters() {
      return FILTERS.map((f) => ({
        value: f.value,
        label: this.$t(`admin.outcomeReview.filters.${f.key}`),
      }));
    },
    shown() {
      if (this.filter === "all") return this.outcomes;
      return this.outcomes.filter((o) => o.status === this.filter);
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.outcomes = await fetchOutcomeReviews();
      this.loading = false;
    },
    coverStyle(o) {
      return o.cover ? { backgroundImage: `url(${o.cover})` } : {};
    },
    open(o) {
      this.$router.push(this.$loc({ name: this.$routes.admin.outcomes.detail, params: { outcomeId: o.id } }));
    },
  },
};
</script>

<style scoped>
.orl {
  position: relative;
  min-height: 100%;
}
.orl__main {
  position: relative;
  z-index: 1;
  max-width: 56rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.orl__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.orl__filters {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-top: 1.4rem;
  margin-bottom: 1.6rem;
  border-bottom: 1px solid var(--border);
}
.orl__filter {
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
.orl__filter:hover {
  color: var(--pencil);
}
.orl__filter.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.orl__cover {
  height: 9rem;
  background-color: var(--border);
  background-size: cover;
  background-position: center;
  border-bottom: 1px solid var(--border);
}
.orl__body {
  padding: 0.9rem 1rem;
}
.orl__row {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  flex-wrap: wrap;
}
.orl__name {
  font-size: 1rem;
  margin-right: auto;
}
.orl__sub {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.4rem;
}
@media (prefers-reduced-motion: reduce) {
  .orl__filter {
    transition: none;
  }
}
</style>
