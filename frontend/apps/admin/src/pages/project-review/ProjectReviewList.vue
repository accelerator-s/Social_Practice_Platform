<!-- 项目审核列表：待审与已审项目，按状态筛选，点击进入详情审核。
     数据读本地 seed。 -->
<template>
  <div class="prl">
    <PaperBackdrop />
    <AdminHeader />
    <main class="prl__main">
      <HeadingSeparator :caption="$t('admin.projectReview.caption')" />
      <h1 class="prl__title">{{ $t("admin.projectReview.title") }}</h1>

      <nav class="prl__filters" role="tablist">
        <button
          v-for="f in filters"
          :key="f.value"
          type="button"
          class="prl__filter"
          :class="{ 'is-active': f.value === filter }"
          @click="filter = f.value"
        >
          {{ f.label }}
        </button>
      </nav>

      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

      <template v-else>
        <BaseEmpty v-if="!shown.length" :text="$t('admin.projectReview.empty')" icon="alert" />
        <ul v-else class="prl__list">
          <li v-for="p in shown" :key="p.id">
            <BaseCard pad="md" radius="4px" interactive @click.native="open(p)">
              <div class="prl__row">
                <span class="prl__name">{{ p.name }}</span>
                <ReviewStatusTag :status="p.status" />
              </div>
              <p class="prl__sub">{{ p.owner }} · {{ p.school }}</p>
              <p class="prl__intro">{{ p.intro }}</p>
              <p class="prl__meta">{{ p.province }} · {{ $t("admin.projectReview.submittedAt", { at: p.submittedAt }) }}</p>
            </BaseCard>
          </li>
        </ul>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchProjectReviews } from "@shared/data/review.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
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
  name: "ProjectReviewList",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseCard,
    BaseEmpty,
    BaseLoading,
    AdminHeader,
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
.prl {
  position: relative;
  min-height: 100%;
}
.prl__main {
  position: relative;
  z-index: 1;
  max-width: 52rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.prl__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.prl__filters {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-top: 1.4rem;
  border-bottom: 1px solid var(--border);
}
.prl__filter {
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
.prl__filter:hover {
  color: var(--pencil);
}
.prl__filter.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.prl__list {
  margin-top: 1.4rem;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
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
}
.prl__meta {
  font-size: 0.78rem;
  opacity: 0.55;
  margin-top: 0.5rem;
}
@media (prefers-reduced-motion: reduce) {
  .prl__filter {
    transition: none;
  }
}
</style>
