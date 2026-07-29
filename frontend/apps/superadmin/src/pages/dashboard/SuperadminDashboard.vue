<!-- 运维总览：在线数、请求量、告警数等关键指标概要。 -->
<template>
  <div class="ovw__main">
    <HeadingSeparator :caption="$t('superadmin.dashboard.caption')" />
    <h1 class="ovw__title">{{ $t("superadmin.dashboard.title") }}</h1>
    <p class="ovw__note">{{ $t("superadmin.dashboard.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <p v-else-if="loadFailed" class="ovw__note">{{ $t("superadmin.common.loadFailed") }}</p>

    <BaseGrid v-else class="ovw__stats" min="11rem" gap="1rem">
      <BaseCard v-for="m in metrics" :key="m.label" pad="md" radius="8px">
        <p class="ovw__num">{{ m.value }}</p>
        <p class="ovw__label">{{ m.label }}</p>
      </BaseCard>
    </BaseGrid>
  </div>
</template>

<script>
import { fetchOverview } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "SuperadminDashboard",
  components: { HeadingSeparator, BaseCard, BaseGrid, BaseLoading },
  data() {
    return { overview: null, loading: true, loadFailed: false };
  },
  computed: {
    metrics() {
      if (!this.overview) return [];
      const o = this.overview;
      return [
        { label: this.$t("superadmin.dashboard.metrics.onlineUsers"), value: o.onlineUsers },
        { label: this.$t("superadmin.dashboard.metrics.requestsPerMin"), value: o.requestsPerMin },
        { label: this.$t("superadmin.dashboard.metrics.activeAlerts"), value: o.activeAlerts },
        { label: this.$t("superadmin.dashboard.metrics.errorRate"), value: `${o.errorRate}%` },
        { label: this.$t("superadmin.dashboard.metrics.uptimeDays"), value: o.uptimeDays },
        { label: this.$t("superadmin.dashboard.metrics.todayVisits"), value: o.todayVisits },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.loadFailed = false;
      try {
        this.overview = await fetchOverview();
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
.ovw__main {
  max-width: 56rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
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
  font-weight: 600;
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
</style>
