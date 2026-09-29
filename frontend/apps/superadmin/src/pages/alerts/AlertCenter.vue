<!-- 告警中心：告警列表 + 确认/静默动作。 -->
<template>
  <div class="alt__main">
    <HeadingSeparator :caption="$t('superadmin.alerts.caption')" />
    <h1 class="alt__title">{{ $t("superadmin.alerts.title") }}</h1>
    <p class="alt__note">{{ $t("superadmin.alerts.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <template v-else-if="loadFailed" />

    <template v-else>
      <BaseTabs v-model="filter" :items="filters" class="alt__tabs" />


      <BaseEmpty v-if="!visible.length" :text="$t('superadmin.alerts.empty')" icon="bell" />
      <ul v-else class="alt__list">
        <li v-for="a in visible" :key="a.id">
          <BaseCard pad="md" radius="4px">
            <div class="alt__row">
              <BaseTag :variant="a.level === 'critical' ? 'solid' : 'surface'">
                {{ levelLabel(a.level) }}
              </BaseTag>
              <div class="alt__body">
                <span class="alt__name">{{ a.title }}</span>
                <span class="alt__meta">
                  {{ $t("superadmin.alerts.source") }}: {{ a.source }} · {{ a.at }}
                </span>
              </div>
              <BaseTag variant="chip">{{ statusLabel(a.status) }}</BaseTag>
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
    </template>
  </div>
</template>

<script>
import { fetchAlerts, unlockLoginFromAlert, updateAlertStatus } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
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
  components: { HeadingSeparator, BaseCard, BaseTag, BaseButton, BaseTabs, BaseEmpty, BaseLoading },
  data() {
    return {
      alerts: [],
      filter: "all",
      loading: true,
      loadFailed: false,
      saving: false,
      actionFailed: false,
      refreshTimer: null,
    };
  },
  computed: {
    filters() {
      return [
        { label: this.$t("superadmin.alerts.filters.all"), value: "all" },
        { label: this.$t("superadmin.alerts.filters.firing"), value: "firing" },
        { label: this.$t("superadmin.alerts.filters.acknowledged"), value: "acknowledged" },
        { label: this.$t("superadmin.alerts.filters.silenced"), value: "silenced" },
      ];
    },
    visible() {
      if (this.filter === "all") return this.alerts;
      return this.alerts.filter((a) => a.status === this.filter);
    },
  },
  created() {
    this.load();
    this.refreshTimer = window.setInterval(() => this.refresh(), 15000);
  },
  beforeDestroy() {
    window.clearInterval(this.refreshTimer);
  },
  methods: {
    async load() {
      this.loading = true;
      this.loadFailed = false;
      try {
        this.alerts = await fetchAlerts();
      } catch (e) {
        this.loadFailed = true;
        this.$notify(this.$t("superadmin.common.loadFailed"));
      } finally {
        this.loading = false;
      }
    },
    async refresh() {
      try {
        this.alerts = await fetchAlerts();
      } catch (e) {
        // 后台刷新失败时保留当前列表，下一轮继续尝试。
      }
    },
    levelLabel(level) {
      const key = LEVEL_KEYS[level];
      return key ? this.$t(`superadmin.alerts.${key}`) : level;
    },
    statusLabel(status) {
      const key = STATUS_KEYS[status];
      return key ? this.$t(`superadmin.alerts.${key}`) : status;
    },
    async setStatus(alert, status) {
      if (this.saving) return;
      this.saving = true;
      this.actionFailed = false;
      try {
        const updated = await updateAlertStatus(alert.id, status);
        alert.status = updated.status;
      } catch (e) {
        this.actionFailed = true;
        this.$notify(this.$t("superadmin.common.actionFailed"));
      } finally {
        this.saving = false;
      }
    },
    async unlock(alert) {
      if (this.saving) return;
      this.saving = true;
      this.actionFailed = false;
      try {
        const updated = await unlockLoginFromAlert(alert.id);
        Object.assign(alert, updated);
      } catch (e) {
        this.actionFailed = true;
        this.$notify(this.$t("superadmin.common.actionFailed"));
      } finally {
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
.alt__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.alt__tabs {
  margin-top: 1.4rem;
  margin-bottom: 1.2rem;
}
.alt__error {
  margin-bottom: 1rem;
  font-size: 0.85rem;
  color: var(--pencil);
  opacity: 0.8;
}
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
}
.alt__name {
  font-size: 1rem;
}
.alt__meta {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.2rem;
}
.alt__actions {
  display: flex;
  gap: 0.5rem;
}
</style>
