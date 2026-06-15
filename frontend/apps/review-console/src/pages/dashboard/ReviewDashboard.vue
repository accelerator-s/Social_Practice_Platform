<!-- 审核首页：待审项目、待审成果、已审历史与数量统计概览。
     数据读本地 seed，审核动作仅改内存，刷新后还原。 -->
<template>
  <div class="rv-dash">
    <PaperBackdrop />
    <ReviewHeader />
    <main class="rv-dash__main">
      <HeadingSeparator caption="REVIEW · 审核控制台" />
      <h1 class="rv-dash__title">审核首页</h1>
      <p class="rv-dash__note">
        以下统计与待办均为模拟数据；审核裁决仅在内存生效，刷新后还原。正式部署由独立账号与服务端鉴权强隔离。
      </p>

      <BaseLoading v-if="loading" text="加载中…" />

      <template v-else>
        <BaseGrid class="rv-dash__stats" min="11rem" gap="1rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="4px">
            <p class="rv-dash__stat-num">{{ s.value }}</p>
            <p class="rv-dash__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <section class="rv-dash__section">
          <div class="rv-dash__section-head">
            <h2 class="rv-dash__section-title">待审项目</h2>
            <router-link class="rv-dash__more" :to="{ name: 'ProjectReviewList' }">
              全部项目审核
            </router-link>
          </div>
          <BaseEmpty v-if="!pendingProjects.length" text="暂无待审项目" icon="check" />
          <ul v-else class="rv-dash__list">
            <li v-for="p in pendingProjects" :key="p.id">
              <BaseCard
                pad="md"
                radius="4px"
                interactive
                @click.native="openProject(p)"
              >
                <div class="rv-dash__row">
                  <span class="rv-dash__name">{{ p.name }}</span>
                  <ReviewStatusTag :status="p.status" />
                </div>
                <p class="rv-dash__sub">{{ p.owner }} · {{ p.school }} · 提交于 {{ p.submittedAt }}</p>
              </BaseCard>
            </li>
          </ul>
        </section>

        <section class="rv-dash__section">
          <div class="rv-dash__section-head">
            <h2 class="rv-dash__section-title">待审成果</h2>
            <router-link class="rv-dash__more" :to="{ name: 'OutcomeReviewList' }">
              全部成果审核
            </router-link>
          </div>
          <BaseEmpty v-if="!pendingOutcomes.length" text="暂无待审成果" icon="check" />
          <ul v-else class="rv-dash__list">
            <li v-for="o in pendingOutcomes" :key="o.id">
              <BaseCard
                pad="md"
                radius="4px"
                interactive
                @click.native="openOutcome(o)"
              >
                <div class="rv-dash__row">
                  <span class="rv-dash__name">{{ o.title }}</span>
                  <ReviewStatusTag :status="o.type" />
                  <ReviewStatusTag :status="o.status" />
                </div>
                <p class="rv-dash__sub">{{ o.project }} · {{ o.submittedBy }} · 提交于 {{ o.submittedAt }}</p>
              </BaseCard>
            </li>
          </ul>
        </section>
      </template>
    </main>
  </div>
</template>

<script>
import {
  fetchReviewStats,
  fetchProjectReviews,
  fetchOutcomeReviews,
} from "@shared/data/review.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ReviewHeader from "../../components/shell/ReviewHeader.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

export default {
  name: "ReviewDashboard",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseEmpty,
    BaseLoading,
    ReviewHeader,
    ReviewStatusTag,
  },
  data() {
    return { stats: null, projects: [], outcomes: [], loading: true };
  },
  computed: {
    statItems() {
      if (!this.stats) return [];
      return [
        { label: "待审项目", value: this.stats.pendingProjects },
        { label: "待审成果", value: this.stats.pendingOutcomes },
        { label: "已审记录", value: this.stats.reviewedTotal },
        { label: "治理标记", value: this.stats.flagged },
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
      [this.stats, this.projects, this.outcomes] = await Promise.all([
        fetchReviewStats(),
        fetchProjectReviews(),
        fetchOutcomeReviews(),
      ]);
      this.loading = false;
    },
    openProject(p) {
      this.$router.push({ name: "ProjectReviewDetail", params: { id: p.id } });
    },
    openOutcome(o) {
      this.$router.push({ name: "OutcomeReviewDetail", params: { id: o.id } });
    },
  },
};
</script>

<style scoped>
.rv-dash {
  position: relative;
  min-height: 100%;
}
.rv-dash__main {
  position: relative;
  z-index: 1;
  max-width: 56rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.rv-dash__title {
  font-family: "ShipleyRegular", serif;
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
  font-family: "SabonLTStd", Georgia, serif;
  font-size: 2rem;
  font-weight: bold;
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
  gap: 0.8rem;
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
</style>
