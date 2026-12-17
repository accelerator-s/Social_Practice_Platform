<!-- 成果审核列表：待审 / 已审成果，按状态筛选。点击进入详情审核。 -->
<template>
  <div class="orl__main">
      <HeadingSeparator :caption="$t('admin.outcomeReview.caption')" />
      <h1 class="orl__title">{{ $t("admin.outcomeReview.title") }}</h1>

      <BaseTabs v-model="filter" :items="filters" class="orl__tabs" />

      <ReviewListTools v-model="search" :placeholder="$t('admin.common.outcomeSearch')" :count="shown.length" :loading="loading" @refresh="load" />
      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />
      <ReviewLoadError v-else-if="loadError" :message="loadError" @retry="load" />

      <template v-else>
        <BaseEmpty v-if="!shown.length" :text="$t('admin.outcomeReview.empty')" icon="alert" />
        <BaseGrid v-else min="16rem" gap="0.8rem">
          <BaseCard
            v-for="o in shown"
            :key="o.id"
            pad="none"
            radius="8px"
            interactive
            @click="open(o)"
          >
            <div class="orl__cover" :style="coverStyle(o)">
              <span v-if="!o.cover" class="orl__placeholder">
                <BaseIcon :name="typeIcon(o)" :size="26" />
                {{ $t(`outcome.${o.type}`) }}
              </span>
            </div>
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
  </div>
</template>

<script>
import ReviewListTools from "../../components/review/ReviewListTools.vue";
import ReviewLoadError from "../../components/review/ReviewLoadError.vue";
import { fetchOutcomeReviews } from "@shared/data/review.js";
import { OUTCOME_TYPE_ICONS } from "@shared/data/outcome-media.js";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseTabs from "@shared/components/ui/BaseTabs.vue";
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
    ReviewListTools,
    ReviewLoadError,
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseEmpty,
    BaseIcon,
    BaseLoading,
    BaseTabs,
    ReviewStatusTag,
  },
  data() {
    return { outcomes: [], search: "", loadError: "", loading: true, filter: "pending" };
  },
  computed: {
    filters() {
      return FILTERS.map((f) => ({
        value: f.value,
        label: this.$t(`admin.outcomeReview.filters.${f.key}`),
      }));
    },
    shown() {
      const query = this.search.trim().toLocaleLowerCase();
      return this.outcomes.filter((o) =>
        (this.filter === "all" || o.status === this.filter) &&
        [o.title, o.project, o.submittedBy].some((value) => String(value || "").toLocaleLowerCase().includes(query))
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
        this.outcomes = await fetchOutcomeReviews();
      } catch (e) {
        this.loadError = e.message || this.$t("admin.common.loadFailed");
      } finally {
        this.loading = false;
      }
    },
    typeIcon(o) {
      return OUTCOME_TYPE_ICONS[o.type] || "article";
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
.orl__main {
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.orl__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.orl__tabs {
  margin-top: 1.4rem;
  margin-bottom: 1.3rem;
}
.orl__cover {
  height: 7.5rem;
  background-color: var(--border);
  background-size: cover;
  background-position: center;
  border-bottom: 1px solid var(--border);
}
/* 无封面成果显示类型图标，审核员不用点进去就能分辨视频、文档或链接。 */
.orl__placeholder {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.4rem;
  background: var(--accent-soft);
  color: var(--pencil);
  font-size: 0.8rem;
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
@media (max-width: 36rem) {
  .orl__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
}
</style>
