<!-- 运行统计：站点累计指标 + 近月趋势。 -->
<template>
  <div class="rst__main">
    <HeadingSeparator :caption="$t('superadmin.stats.caption')" />
    <h1 class="rst__title">{{ $t("superadmin.stats.title") }}</h1>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed || stale" :stale="stale" @retry="load()" />

    <template v-if="!loading && !loadFailed">
      <BaseGrid class="rst__totals" min="10rem" gap="1rem">
        <BaseCard v-for="t in totalCards" :key="t.label" pad="md" radius="4px">
          <p class="rst__num">{{ t.value }}</p>
          <p class="rst__label">{{ t.label }}</p>
        </BaseCard>
      </BaseGrid>

      <section class="rst__section">
        <h2 class="rst__sec-title">{{ $t("superadmin.stats.monthlyTitle") }}</h2>
        <SuperadminTable :columns="columns" :rows="monthly" />
      </section>
    </template>
  </div>
</template>

<script>
import { fetchRunStats } from "@shared/data/superadmin.js";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import autoRefresh from "../../mixins/auto-refresh.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

export default {
  name: "RunStats",
  mixins: [autoRefresh],
  components: { OpsLoadError, HeadingSeparator, BaseCard, BaseGrid, BaseLoading, SuperadminTable },
  data() {
    return { stats: null };
  },
  computed: {
    totalCards() {
      if (!this.stats) return [];
      const t = this.stats.totals;
      return [
        { label: this.$t("superadmin.stats.totals.users"), value: t.users },
        { label: this.$t("superadmin.stats.totals.projects"), value: t.projects },
        { label: this.$t("superadmin.stats.totals.results"), value: t.results },
        { label: this.$t("superadmin.stats.totals.visitsToday"), value: t.visitsToday },
      ];
    },
    monthly() {
      return this.stats ? this.stats.monthly : [];
    },
    columns() {
      return [
        { key: "month", label: this.$t("superadmin.stats.colMonth") },
        { key: "visits", label: this.$t("superadmin.stats.colVisits"), align: "right" },
        { key: "newUsers", label: this.$t("superadmin.stats.colNewUsers"), align: "right" },
        { key: "newProjects", label: this.$t("superadmin.stats.colNewProjects"), align: "right" },
        { key: "newResults", label: this.$t("superadmin.stats.colNewResults"), align: "right" },
      ];
    },
  },
  methods: {
    fetchSnapshot: fetchRunStats,
    applySnapshot(stats) {
      this.stats = stats;
    },
  },
};
</script>

<style scoped>
.rst__main {
  max-width: 56rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.rst__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.rst__totals { margin-top: 1.2rem; }
.rst__num {
  font-size: 2rem;
  font-weight: bold;
  font-variant-numeric: lining-nums tabular-nums;
  font-feature-settings: "lnum" 1, "tnum" 1;
  line-height: 1;
  color: var(--pencil);
}
.rst__label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.3rem;
}
.rst__section {
  margin-top: 2.4rem;
}
.rst__sec-title {
  font-size: 1.2rem;
  margin-bottom: 1rem;
}
@media (max-width: 40rem) { .rst__main { padding: var(--page-heading-gap) 1rem 3rem; } }
</style>
