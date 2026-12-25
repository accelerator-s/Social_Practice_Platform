<!-- 运维总览：在线数、请求量、告警数等关键指标概要 + 趋势与分布图表。 -->
<template>
  <div class="ovw__main">
    <HeadingSeparator :caption="$t('superadmin.dashboard.caption')" />
    <h1 class="ovw__title">{{ $t("superadmin.dashboard.title") }}</h1>
    <p class="ovw__note">{{ $t("superadmin.dashboard.note") }}</p>

    <OpsRefresh :updated-at="updatedAt" :busy="loading" @refresh="load" />
    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed" @retry="load" />

    <template v-else>
      <BaseGrid class="ovw__stats" min="14rem" gap="1rem">
        <BaseCard v-for="m in metrics" :key="m.label" pad="md" radius="8px">
          <p class="ovw__num">{{ m.value }}</p>
          <router-link v-if="m.to" class="ovw__link ovw__label" :to="$loc(m.to)">
            {{ m.label }} <BaseIcon name="arrow-right" :size="15" />
          </router-link>
          <p v-else class="ovw__label">{{ m.label }}</p>
        </BaseCard>
      </BaseGrid>

      <section class="ovw__section">
        <BaseCard pad="md" radius="8px">
          <h2 class="ovw__sec-title">{{ $t("superadmin.dashboard.charts.requestTrend.title") }}</h2>
          <BaseTabs :value="ranges.hours" :items="hourTabs" class="ovw__tabs" @input="setRange('hours', $event)" />
          <ChartPanel :option="requestTrendChart" height="18rem" />
        </BaseCard>
      </section>

      <section class="ovw__section">
        <BaseGrid min="20rem" gap="1rem">
          <BaseCard pad="md" radius="8px">
            <h2 class="ovw__sec-title">{{ $t("superadmin.dashboard.charts.visitTrend.title") }}</h2>
            <BaseTabs :value="ranges.days" :items="dayTabs" class="ovw__tabs" @input="setRange('days', $event)" />
            <ChartPanel :option="visitTrendChart" height="14rem" />
          </BaseCard>
          <BaseCard pad="md" radius="8px">
            <h2 class="ovw__sec-title">{{ $t("superadmin.dashboard.charts.userTrend.title") }}</h2>
            <BaseTabs :value="ranges.months" :items="monthTabs" class="ovw__tabs" @input="setRange('months', $event)" />
            <ChartPanel :option="userTrendChart" height="14rem" />
          </BaseCard>
        </BaseGrid>
      </section>

      <section class="ovw__section">
        <BaseGrid min="20rem" gap="1rem">
          <BaseCard pad="md" radius="8px">
            <h2 class="ovw__sec-title">{{ $t("superadmin.dashboard.charts.review.projects") }}</h2>
            <ChartPanel :option="projectReviewChart" height="15rem" />
          </BaseCard>
          <BaseCard pad="md" radius="8px">
            <h2 class="ovw__sec-title">{{ $t("superadmin.dashboard.charts.review.outcomes") }}</h2>
            <ChartPanel :option="outcomeReviewChart" height="15rem" />
          </BaseCard>
        </BaseGrid>
      </section>
    </template>
  </div>
</template>

<script>
import { fetchOverview, fetchOverviewTrends } from "@shared/data/superadmin.js";
import { onThemeChange } from "@shared/theme.js";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import OpsRefresh from "../../components/feedback/OpsRefresh.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseTabs from "@shared/components/ui/BaseTabs.vue";
import ChartPanel from "../../components/charts/ChartPanel.vue";
import {
  readChartPalette,
  requestTrendOption,
  visitTrendOption,
  userTrendOption,
  reviewDonutOption,
} from "../../components/charts/chart-options.js";

export default {
  name: "SuperadminDashboard",
  components: { OpsLoadError, OpsRefresh, HeadingSeparator, BaseIcon, BaseCard, BaseGrid, BaseLoading, BaseTabs, ChartPanel },
  data() {
    return {
      overview: null,
      trends: null,
      ranges: { hours: 24, days: 30, months: 6 },
      updatedAt: 0, loading: true,
      loadFailed: false,
      // 主题切换时自增，驱动图表 option 重取 CSS 变量配色。
      themeVersion: 0,
    };
  },
  computed: {
    metrics() {
      if (!this.overview) return [];
      const o = this.overview;
      return [
        { label: this.$t("superadmin.dashboard.metrics.onlineUsers"), value: o.onlineUsers },
        { label: this.$t("superadmin.dashboard.metrics.requestsPerMin"), value: o.requestsPerMin, to: { name: this.$routes.superadmin.monitoring } },
        { label: this.$t("superadmin.dashboard.metrics.activeAlerts"), value: o.activeAlerts, to: { name: this.$routes.superadmin.alerts, query: { status: "firing" } } },
        { label: this.$t("superadmin.dashboard.metrics.errorRate"), value: `${o.errorRate}%` },
        { label: this.$t("superadmin.dashboard.metrics.uptimeDays"), value: o.uptimeDays },
        { label: this.$t("superadmin.dashboard.metrics.todayVisits"), value: o.todayVisits, to: { name: this.$routes.superadmin.stats } },
      ];
    },
    palette() {
      // 引用 themeVersion 建立依赖，data-theme 切换后重新读取变量。
      void this.themeVersion;
      return readChartPalette();
    },
    hourTabs() {
      return [
        { label: this.$t("superadmin.dashboard.charts.ranges.h24"), value: 24 },
        { label: this.$t("superadmin.dashboard.charts.ranges.h48"), value: 48 },
        { label: this.$t("superadmin.dashboard.charts.ranges.d7"), value: 168 },
      ];
    },
    dayTabs() {
      return [
        { label: this.$t("superadmin.dashboard.charts.ranges.d30"), value: 30 },
        { label: this.$t("superadmin.dashboard.charts.ranges.d60"), value: 60 },
        { label: this.$t("superadmin.dashboard.charts.ranges.d90"), value: 90 },
      ];
    },
    monthTabs() {
      return [
        { label: this.$t("superadmin.dashboard.charts.ranges.m6"), value: 6 },
        { label: this.$t("superadmin.dashboard.charts.ranges.m12"), value: 12 },
      ];
    },
    requestTrendChart() {
      return requestTrendOption({
        points: this.trends ? this.trends.requestTrend : [],
        labels: {
          requests: this.$t("superadmin.dashboard.charts.requestTrend.requests"),
          errors: this.$t("superadmin.dashboard.charts.requestTrend.errors"),
        },
        palette: this.palette,
      });
    },
    visitTrendChart() {
      return visitTrendOption({
        points: this.trends ? this.trends.visitTrend : [],
        label: this.$t("superadmin.dashboard.charts.visitTrend.visits"),
        palette: this.palette,
      });
    },
    userTrendChart() {
      return userTrendOption({
        points: this.trends ? this.trends.userTrend : [],
        label: this.$t("superadmin.dashboard.charts.userTrend.newUsers"),
        palette: this.palette,
      });
    },
    projectReviewChart() {
      return this.reviewChart(this.trends ? this.trends.reviewDistribution.projects : null);
    },
    outcomeReviewChart() {
      return this.reviewChart(this.trends ? this.trends.reviewDistribution.outcomes : null);
    },
  },
  created() {
    this._offTheme = onThemeChange(() => {
      this.themeVersion += 1;
    });
    this.load();
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
  },
  methods: {
    async load() {
      this._trendsSeq = (this._trendsSeq || 0) + 1;
      this.loading = true;
      this.loadFailed = false;
      try {
        const [overview, trends] = await Promise.all([fetchOverview(), fetchOverviewTrends(this.ranges)]);
        this.overview = overview;
        this.trends = trends;
        this._appliedRanges = { ...this.ranges };
        this.updatedAt = Date.now();
      } catch (e) {
        this.loadFailed = true;
      } finally {
        this.loading = false;
      }
    },
    setRange(key, value) {
      if (this.ranges[key] === value) return;
      this.ranges[key] = value;
      this.reloadTrends();
    },
    async reloadTrends() {
      // 序号守卫：快速切换档位时丢弃过期响应，保证图与选中档一致。
      const seq = (this._trendsSeq = (this._trendsSeq || 0) + 1);
      try {
        const trends = await fetchOverviewTrends(this.ranges);
        if (seq !== this._trendsSeq) return;
        this.trends = trends;
        this._appliedRanges = { ...this.ranges };
      } catch (e) {
        if (seq !== this._trendsSeq) return;
        this.$notify(this.$t("superadmin.common.loadFailed"));
        // 失败时回滚到最近一次成功档位，避免高亮档与图上数据不一致。
        if (this._appliedRanges) this.ranges = { ...this._appliedRanges };
      }
    },
    reviewChart(counts) {
      const safe = counts || { pending: 0, approved: 0, rejected: 0 };
      return reviewDonutOption({
        items: [
          { name: this.$t("superadmin.dashboard.charts.review.pending"), value: safe.pending },
          { name: this.$t("superadmin.dashboard.charts.review.approved"), value: safe.approved },
          { name: this.$t("superadmin.dashboard.charts.review.rejected"), value: safe.rejected },
        ],
        palette: this.palette,
      });
    },
  },
};
</script>

<style scoped>
.ovw__main {
  max-width: 56rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.ovw__title {
  font-weight: 700;
  font-size: clamp(1.8rem, 4vw, 2.8rem);
  margin-top: 0.6rem;
}
.ovw__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.ovw__stats {
  margin-top: 1.8rem;
}
.ovw__num {
  font-size: 2rem;
  font-weight: bold;
  font-variant-numeric: lining-nums tabular-nums;
  font-feature-settings: "lnum" 1, "tnum" 1;
  line-height: 1;
  color: var(--pencil);
}
.ovw__label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.3rem;
}
.ovw__section {
  margin-top: 1.6rem;
}
.ovw__tabs {
  margin-bottom: 0.8rem;
}
.ovw__link {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
  color: var(--pencil);
  opacity: 1;
  text-decoration: none;
}
.ovw__link:hover { text-decoration: underline; }
.ovw__sec-title {
  font-size: 1.05rem;
  margin-bottom: 0.8rem;
}
@media (max-width: 40rem) {
  .ovw__main { padding: var(--page-heading-gap) 1rem 3rem; }
  .ovw__stats { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0.7rem; margin-top: 1.2rem; }
  .ovw__num { font-size: 1.6rem; overflow-wrap: anywhere; }
}
</style>
