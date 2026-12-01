<!-- 项目审核列表：待审与已审项目，按状态筛选，点击进入详情审核。 -->
<template>
  <div class="prl__main">
      <HeadingSeparator :caption="$t('admin.projectReview.caption')" />
      <h1 class="prl__title">{{ $t("admin.projectReview.title") }}</h1>

      <BaseTabs v-model="filter" :items="filters" class="prl__tabs" />

      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

      <template v-else>
        <BaseEmpty v-if="!shown.length" :text="$t('admin.projectReview.empty')" icon="alert" />
        <ul v-else class="prl__list">
          <li v-for="p in shown" :key="p.id">
            <BaseCard pad="md" radius="8px" interactive @click="open(p)">
              <div class="prl__row">
                <span class="prl__name">{{ p.name }}</span>
                <ReviewStatusTag :status="p.status" />
              </div>
              <p class="prl__sub">{{ p.owner }} · {{ p.school }}</p>
              <p class="prl__intro">{{ p.intro }}</p>
              <p class="prl__meta">{{ locationLine(p) }} · {{ $t("admin.projectReview.submittedAt", { at: p.submittedAt }) }}</p>
            </BaseCard>
          </li>
        </ul>
      </template>
  </div>
</template>

<script>
import { fetchProjectReviews } from "@shared/data/review.js";
import { locationLineLabel } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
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
  name: "ProjectReviewList",
  components: {
    HeadingSeparator,
    BaseCard,
    BaseEmpty,
    BaseLoading,
    BaseTabs,
    ReviewStatusTag,
  },
  data() {
    return { projects: [], loading: true, filter: "pending" };
  },
  computed: {
    filters() {
      return FILTERS.map((f) => ({
        value: f.value,
        label: this.$t(`admin.projectReview.filters.${f.key}`),
      }));
    },
    shown() {
      if (this.filter === "all") return this.projects;
      return this.projects.filter((p) => p.status === this.filter);
    },
  },
  created() {
    this.load();
  },
  methods: {
    locationLine(p) {
      return locationLineLabel(p.locations, (key, params) => this.$t(key, params));
    },
    async load() {
      this.loading = true;
      this.projects = await fetchProjectReviews();
      this.loading = false;
    },
    open(p) {
      this.$router.push(this.$loc({ name: this.$routes.admin.projects.detail, params: { projectId: p.id } }));
    },
  },
};
</script>

<style scoped>
.prl__main {
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.prl__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.prl__tabs {
  margin-top: 1.4rem;
}
.prl__list {
  margin-top: 1.4rem;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.prl__row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
}
.prl__name {
  font-size: 1.1rem;
  margin-right: auto;
}
.prl__sub {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.3rem;
}
.prl__intro {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
  margin-top: 0.5rem;
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.prl__meta {
  font-size: 0.78rem;
  opacity: 0.55;
  margin-top: 0.5rem;
}
@media (max-width: 36rem) {
  .prl__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .prl__list {
    margin-top: 1.1rem;
  }
}
</style>
