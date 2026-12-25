<!-- 告警中心：告警列表 + 确认/静默动作。 -->
<template>
  <div class="alt__main">
    <HeadingSeparator :caption="$t('superadmin.alerts.caption')" />
    <h1 class="alt__title">{{ $t("superadmin.alerts.title") }}</h1>

    <BaseTabs :value="filter" :items="filters" class="alt__tabs" @input="changeFilter" />
    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed || stale" :stale="stale" @retry="load()" />

    <template v-if="!loading && !loadFailed">
      <BaseEmpty v-if="!alerts.length" :text="$t('superadmin.alerts.empty')" icon="bell" />
      <p v-else class="alt__count" role="status">{{ $t("superadmin.common.count", { count: total }) }}</p>
      <ul v-if="alerts.length" class="alt__list">
        <li v-for="a in alerts" :key="a.id">
          <BaseCard pad="md" radius="4px">
            <div class="alt__row">
              <OpsTag :status="a.level">
                {{ levelLabel(a.level) }}
              </OpsTag>
              <div class="alt__body">
                <span class="alt__name">{{ a.title }}</span>
                <span class="alt__meta">
                  {{ $t("superadmin.alerts.source") }}: {{ a.source }} · {{ a.at }}
                </span>
              </div>
              <OpsTag :status="a.status">{{ statusLabel(a.status) }}</OpsTag>
              <BaseButton
                v-if="a.unlockAvailable"
                variant="solid"
                size="sm"
                :disabled="saving"
                @click="unlock(a)"
              >
                {{ $t("superadmin.alerts.unlockLogin") }}
              </BaseButton>
              <div v-if="a.status === 'firing'" class="alt__actions">
                <BaseButton variant="outline" size="sm" :disabled="saving" @click="setStatus(a, 'acknowledged')">
                  {{ $t("superadmin.alerts.acknowledge") }}
                </BaseButton>
                <BaseButton variant="outline" size="sm" :disabled="saving" @click="setStatus(a, 'silenced')">
                  {{ $t("superadmin.alerts.silence") }}
                </BaseButton>
              </div>
            </div>
          </BaseCard>
        </li>
      </ul>
      <BasePagination :page="page" :total="total" :page-size="20" @change="changePage" />
    </template>
  </div>
</template>

<script>
import { fetchAlerts, unlockLoginFromAlert, updateAlertStatus } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import OpsTag from "../../components/feedback/OpsTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import autoRefresh from "../../mixins/auto-refresh.js";
import BasePagination from "@shared/components/ui/BasePagination.vue";
import BaseTabs from "@shared/components/ui/BaseTabs.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const LEVEL_KEYS = { critical: "levelCritical", warning: "levelWarning", info: "levelInfo" };
const STATUS_KEYS = {
  firing: "statusFiring",
  acknowledged: "statusAcknowledged",
  silenced: "statusSilenced",
};

export default {
  name: "AlertCenter",
  mixins: [autoRefresh],
  components: { HeadingSeparator, BaseCard, OpsTag, BaseButton, BaseTabs, BaseEmpty, BaseLoading, OpsLoadError, BasePagination },
  data() {
    return {
      alerts: [],
      saving: false,
      page: 1,
      total: 0,
    };
  },
  computed: {
    refreshPaused() { return this.saving; },
    filter() {
      const { status } = this.$route.query;
      return Object.keys(STATUS_KEYS).includes(status) ? status : "all";
    },
    filters() {
      return [
        { label: this.$t("superadmin.alerts.filters.all"), value: "all" },
        { label: this.$t("superadmin.alerts.filters.firing"), value: "firing" },
        { label: this.$t("superadmin.alerts.filters.acknowledged"), value: "acknowledged" },
        { label: this.$t("superadmin.alerts.filters.silenced"), value: "silenced" },
      ];
    },
  },
  watch: {
    filter() {
      this.page = 1;
      this.load();
    },
  },
  methods: {
    changeFilter(filter) {
      if (this.saving || filter === this.filter) return;
      const query = filter === "all" ? {} : { status: filter };
      this.$router.replace(this.$loc({ name: this.$routes.superadmin.alerts, query }));
    },
    changePage(page) {
      if (this.saving) return;
      this.page = page;
      this.load();
    },
    fetchSnapshot() {
      return fetchAlerts({ status: this.filter, page: this.page - 1, size: 20 });
    },
    applySnapshot({ items, totalElements }) {
      const lastPage = Math.max(1, Math.ceil(totalElements / 20));
      if (this.page > lastPage) {
        this.page = lastPage;
        return this.load();
      }
      this.alerts = items;
      this.total = totalElements;
    },
    levelLabel(level) {
      const key = LEVEL_KEYS[level];
      return key ? this.$t(`superadmin.alerts.${key}`) : level;
    },
    statusLabel(status) {
      const key = STATUS_KEYS[status];
      return key ? this.$t(`superadmin.alerts.${key}`) : status;
    },
    setStatus(alert, status) {
      return this.perform(() => updateAlertStatus(alert.id, status));
    },
    unlock(alert) {
      return this.perform(() => unlockLoginFromAlert(alert.id));
    },
    async perform(action) {
      if (this.saving) return;
      this.saving = true;
      this.cancelRefresh();
      try {
        await action();
      } catch (error) {
        this.$notify(this.$t("superadmin.common.actionFailed"));
      } finally {
        await this.load();
        this.saving = false;
      }
    },
  },
};
</script>

<style scoped>
.alt__main {
  max-width: 56rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.alt__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.alt__tabs { margin: 1.2rem 0; }
.alt__count { font-size: 0.82rem; margin-bottom: 0.8rem; color: var(--ink-secondary); }
.alt__list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.alt__row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.alt__body {
  display: flex;
  flex-direction: column;
  margin-right: auto;
  min-width: 0;
  overflow-wrap: anywhere;
}
.alt__name {
  font-size: 1rem;
}
.alt__meta {
  font-size: 0.8rem;
  color: var(--ink-secondary);
  margin-top: 0.2rem;
}
.alt__actions {
  display: flex;
  gap: 0.5rem;
}
@media (max-width: 40rem) {
  .alt__main { padding: var(--page-heading-gap) 1rem 3rem; }
  .alt__body { order: -1; width: 100%; }
  .alt__actions { flex-wrap: wrap; }
}
</style>
