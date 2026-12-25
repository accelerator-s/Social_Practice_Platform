<!-- 流量监控：请求量趋势 + 接口指标。 -->
<template>
  <div class="mon__main">
    <HeadingSeparator :caption="$t('superadmin.monitoring.caption')" />
    <h1 class="mon__title">{{ $t("superadmin.monitoring.title") }}</h1>
    <p class="mon__note">{{ $t("superadmin.monitoring.note") }}</p>

    <OpsRefresh :updated-at="updatedAt" :busy="loading" @refresh="load" />
    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed" @retry="load" />

    <template v-else>
      <section class="mon__section">
        <h2 class="mon__sec-title">{{ $t("superadmin.monitoring.trafficTitle") }}</h2>
        <BaseCard pad="md" radius="8px">
          <ChartPanel :option="trend" height="16rem" />
          <p class="mon__summary">{{ $t("superadmin.monitoring.summary", totals) }}</p>
        </BaseCard>
      </section>

      <section class="mon__section">
        <h2 class="mon__sec-title">{{ $t("superadmin.monitoring.endpointsTitle") }}</h2>
        <BaseEmpty v-if="!endpoints.length" :text="$t('superadmin.monitoring.empty')" />
        <SuperadminTable v-else :columns="columns" :rows="endpoints">
          <template #errRate="{ row }">{{ row.errRate }}%</template>
        </SuperadminTable>
      </section>
    </template>
  </div>
</template>

<script>
import { fetchMonitoring } from "@shared/data/superadmin.js";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import OpsRefresh from "../../components/feedback/OpsRefresh.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import { onThemeChange } from "@shared/theme.js";
import ChartPanel from "../../components/charts/ChartPanel.vue";
import { readChartPalette, requestTrendOption } from "../../components/charts/chart-options.js";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

export default {
  name: "TrafficMonitoring",
  components: { OpsLoadError, OpsRefresh, HeadingSeparator, BaseLoading, BaseCard, BaseEmpty, ChartPanel, SuperadminTable },
  data() {
    return { themeVersion: 0, traffic: [], endpoints: [], updatedAt: 0, loading: true, loadFailed: false };
  },
  computed: {
    columns() {
      return [
        { key: "path", label: this.$t("superadmin.monitoring.colPath") },
        { key: "requests", label: this.$t("superadmin.dashboard.charts.requestTrend.requests"), align: "right" },
        { key: "errors", label: this.$t("superadmin.dashboard.charts.requestTrend.errors"), align: "right" },
        { key: "qps", label: this.$t("superadmin.monitoring.colQps"), align: "right" },
        { key: "p95", label: this.$t("superadmin.monitoring.colP95"), align: "right" },
        { key: "errRate", label: this.$t("superadmin.monitoring.colErrRate"), align: "right" },
      ];
    },
    trend() {
      void this.themeVersion;
      return requestTrendOption({
        points: this.traffic.map(point => ({ ...point, hour: point.time })),
        labels: {
          requests: this.$t("superadmin.dashboard.charts.requestTrend.requests"),
          errors: this.$t("superadmin.dashboard.charts.requestTrend.errors"),
        },
        palette: readChartPalette(),
      });
    },
    totals() {
      return this.traffic.reduce((sum, point) => ({
        requests: sum.requests + point.requests, errors: sum.errors + point.errors,
      }), { requests: 0, errors: 0 });
    },
  },
  created() {
    this._offTheme = onThemeChange(() => { this.themeVersion++; });
    this.load();
  },
  beforeDestroy() { this._offTheme(); },
  methods: {
    async load() {
      this.loading = true;
      this.loadFailed = false;
      try {
        const m = await fetchMonitoring();
        this.traffic = m.traffic;
        this.endpoints = m.endpoints;
        this.updatedAt = Date.now();
      } catch (e) {
        this.loadFailed = true;
      } finally {
        this.loading = false;
      }
    },
  },
};
</script>

<style scoped>
.mon__main {
  max-width: 56rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.mon__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.mon__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.mon__section {
  margin-top: 2rem;
}
.mon__sec-title {
  font-size: 1.2rem;
  margin-bottom: 1rem;
}
.mon__summary { font-size: 0.85rem; color: var(--ink-secondary); margin-top: 0.8rem; }
@media (max-width: 40rem) { .mon__main { padding: var(--page-heading-gap) 1rem 3rem; } }
</style>
