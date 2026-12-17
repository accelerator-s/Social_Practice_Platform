<!-- 审核首页：待审项目、待审成果、已审历史与数量统计概览。 -->
<template>
  <div class="rv-dash__main">
      <HeadingSeparator :caption="$t('admin.dashboard.caption')" />
      <h1 class="rv-dash__title">{{ $t("admin.dashboard.title") }}</h1>
      <p class="rv-dash__note">
        {{ $t("admin.dashboard.note") }}
      </p>

      <BaseButton variant="outline" size="sm" :disabled="loading" @click="load">{{ $t("admin.common.refresh") }}</BaseButton>
      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />
      <ReviewLoadError v-else-if="loadError" :message="loadError" @retry="load" />

      <template v-else>
        <BaseGrid class="rv-dash__stats" min="11rem" gap="1rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="8px">
            <p class="rv-dash__stat-num">{{ s.value }}</p>
            <p class="rv-dash__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <section class="rv-dash__section">
          <div class="rv-dash__section-head">
            <h2 class="rv-dash__section-title">{{ $t("admin.dashboard.pendingProjectsTitle") }}</h2>
            <router-link class="rv-dash__more" :to="$loc({ name: $routes.admin.projects.list })">
              {{ $t("admin.dashboard.allProjects") }}
            </router-link>
          </div>
          <BaseEmpty v-if="!pendingProjects.length" :text="$t('admin.dashboard.emptyProjects')" icon="check" />
          <ul v-else class="rv-dash__list">
            <li v-for="p in pendingProjects" :key="p.id">
              <BaseCard
                pad="md"
                radius="8px"
                interactive
                @click="openProject(p)"
              >
                <div class="rv-dash__row">
                  <span class="rv-dash__name">{{ p.name }}</span>
                  <ReviewStatusTag :status="p.status" />
                </div>
                <p class="rv-dash__sub">{{ p.owner }} · {{ p.school }} · {{ $t("admin.dashboard.submittedAt", { at: p.submittedAt }) }}</p>
              </BaseCard>
            </li>
          </ul>
        </section>

        <section class="rv-dash__section">
          <div class="rv-dash__section-head">
            <h2 class="rv-dash__section-title">{{ $t("admin.dashboard.pendingOutcomesTitle") }}</h2>
            <router-link class="rv-dash__more" :to="$loc({ name: $routes.admin.outcomes.list })">
              {{ $t("admin.dashboard.allOutcomes") }}
            </router-link>
          </div>
          <BaseEmpty v-if="!pendingOutcomes.length" :text="$t('admin.dashboard.emptyOutcomes')" icon="check" />
          <ul v-else class="rv-dash__list">
            <li v-for="o in pendingOutcomes" :key="o.id">
              <BaseCard
                pad="md"
                radius="8px"
                interactive
                @click="openOutcome(o)"
              >
                <div class="rv-dash__row">
                  <span class="rv-dash__name">{{ o.title }}</span>
                  <ReviewStatusTag :status="o.type" />
                  <ReviewStatusTag :status="o.status" />
                </div>
                <p class="rv-dash__sub">{{ o.project }} · {{ o.submittedBy }} · {{ $t("admin.dashboard.submittedAt", { at: o.submittedAt }) }}</p>
              </BaseCard>
            </li>
          </ul>
        </section>
      </template>
  </div>
</template>

<script>
import ReviewLoadError from "../../components/review/ReviewLoadError.vue";
import {
  fetchReviewStats,
  fetchProjectReviews,
  fetchOutcomeReviews,
} from "@shared/data/review.js";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

export default {
  name: "ReviewDashboard",
  components: {
    ReviewLoadError,
    BaseButton,
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseEmpty,
    BaseLoading,
    ReviewStatusTag,
  },
  data() {
    return { stats: null, projects: [], outcomes: [], loadError: "", loading: true };
  },
  computed: {
    statItems() {
      if (!this.stats) return [];
      return [
        { label: this.$t("admin.dashboard.stats.pendingProjects"), value: this.stats.pendingProjects },
        { label: this.$t("admin.dashboard.stats.pendingOutcomes"), value: this.stats.pendingOutcomes },
        { label: this.$t("admin.dashboard.stats.reviewedTotal"), value: this.stats.reviewedTotal },
        { label: this.$t("admin.dashboard.stats.flagged"), value: this.stats.flagged },
      ];
    },
    pendingProjects() {
      return this.projects.filter((p) => p.status === "pending");
    },
    pendingOutcomes() {
      return this.outcomes.filter((o) => o.status === "pending");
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
        [this.stats, this.projects, this.outcomes] = await Promise.all([fetchReviewStats(), fetchProjectReviews(), fetchOutcomeReviews()]);
      } catch (e) {
        this.loadError = e.message || this.$t("admin.common.loadFailed");
      } finally {
        this.loading = false;
      }
    },
    openProject(p) {
      this.$router.push(this.$loc({ name: this.$routes.admin.projects.detail, params: { projectId: p.id } }));
    },
    openOutcome(o) {
      this.$router.push(this.$loc({ name: this.$routes.admin.outcomes.detail, params: { outcomeId: o.id } }));
    },
  },
};
</script>

<style scoped>
.rv-dash__main {
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.rv-dash__title {
  font-weight: 700;
  font-size: clamp(1.8rem, 4vw, 2.8rem);
  margin-top: 0.6rem;
}
.rv-dash__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.rv-dash__stats {
  margin-top: 1.8rem;
}
.rv-dash__stat-num {
  font-weight: 700;
  font-size: 2rem;
  font-variant-numeric: lining-nums tabular-nums;
  font-feature-settings: "lnum" 1, "tnum" 1;
  line-height: 1;
  letter-spacing: 0;
  color: var(--pencil);
}
.rv-dash__stat-label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.2rem;
}
.rv-dash__section {
  margin-top: 2.4rem;
}
.rv-dash__section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 1rem;
}
.rv-dash__section-title {
  font-size: 1.2rem;
}
.rv-dash__more {
  font-size: 0.82rem;
  opacity: 0.7;
  color: var(--ink);
}
.rv-dash__more:hover {
  opacity: 1;
  color: var(--pencil);
}
.rv-dash__list {
  margin-top: 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.rv-dash__row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
}
.rv-dash__name {
  font-size: 1.05rem;
  margin-right: auto;
}
.rv-dash__sub {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.4rem;
}
@media (max-width: 36rem) {
  .rv-dash__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .rv-dash__stats {
    margin-top: 1.4rem;
  }
  .rv-dash__section {
    margin-top: 2rem;
  }
}
</style>
