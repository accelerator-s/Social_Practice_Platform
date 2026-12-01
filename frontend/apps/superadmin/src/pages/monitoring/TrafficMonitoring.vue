<!-- 流量监控：请求量趋势 + 接口指标。 -->
<template>
  <div class="mon__main">
    <HeadingSeparator :caption="$t('superadmin.monitoring.caption')" />
    <h1 class="mon__title">{{ $t("superadmin.monitoring.title") }}</h1>
    <p class="mon__note">{{ $t("superadmin.monitoring.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <template v-else-if="loadFailed" />

    <template v-else>
      <section class="mon__section">
        <h2 class="mon__sec-title">{{ $t("superadmin.monitoring.trafficTitle") }}</h2>
        <ul class="mon__bars">
          <li v-for="p in traffic" :key="p.time" class="mon__bar-row">
            <span class="mon__bar-time">{{ p.time }}</span>
            <span class="mon__bar-track">
              <span class="mon__bar-fill" :style="{ width: barWidth(p.requests) }"></span>
            </span>
            <span class="mon__bar-val">{{ p.requests }}</span>
          </li>
        </ul>
      </section>

      <section class="mon__section">
        <h2 class="mon__sec-title">{{ $t("superadmin.monitoring.endpointsTitle") }}</h2>
        <SuperadminTable :columns="columns" :rows="endpoints">
          <template #errRate="{ row }">{{ row.errRate }}%</template>
        </SuperadminTable>
      </section>
    </template>
  </div>
</template>

<script>
import { fetchMonitoring } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

export default {
  name: "TrafficMonitoring",
  components: { HeadingSeparator, BaseLoading, SuperadminTable },
  data() {
    return { traffic: [], endpoints: [], loading: true, loadFailed: false };
  },
  computed: {
    columns() {
      return [
        { key: "path", label: this.$t("superadmin.monitoring.colPath") },
        { key: "qps", label: this.$t("superadmin.monitoring.colQps"), align: "right" },
        { key: "p95", label: this.$t("superadmin.monitoring.colP95"), align: "right" },
        { key: "errRate", label: this.$t("superadmin.monitoring.colErrRate"), align: "right" },
      ];
    },
    peak() {
      return this.traffic.reduce((m, p) => Math.max(m, p.requests), 0) || 1;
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
        const m = await fetchMonitoring();
        this.traffic = m.traffic;
        this.endpoints = m.endpoints;
      } catch (e) {
        this.loadFailed = true;
        this.$notify(this.$t("superadmin.common.loadFailed"));
      } finally {
        this.loading = false;
      }
    },
    barWidth(requests) {
      return `${Math.round((requests / this.peak) * 100)}%`;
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
.mon__bars {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  list-style: none;
}
.mon__bar-row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
}
.mon__bar-time {
  width: 3rem;
  font-size: 0.8rem;
  opacity: 0.6;
  font-variant-numeric: tabular-nums;
}
.mon__bar-track {
  flex: 1;
  height: 0.7rem;
  border-radius: 4px;
  background: var(--placeholder);
  overflow: hidden;
}
.mon__bar-fill {
  display: block;
  height: 100%;
  background: var(--pencil);
  border-radius: 4px;
}
.mon__bar-val {
  width: 3.5rem;
  text-align: right;
  font-size: 0.82rem;
  font-variant-numeric: tabular-nums;
}
</style>
