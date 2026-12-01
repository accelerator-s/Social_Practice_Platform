<!-- 操作日志：只读的操作流水，分页读取。 -->
<template>
  <div class="aud__main">
    <HeadingSeparator :caption="$t('superadmin.audit.caption')" />
    <h1 class="aud__title">{{ $t("superadmin.audit.title") }}</h1>
    <p class="aud__note">{{ $t("superadmin.audit.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <template v-else-if="loadFailed" />

    <template v-else>
      <BaseEmpty v-if="!logs.length" :text="$t('superadmin.audit.empty')" icon="clipboard" />
      <template v-else>
        <SuperadminTable :columns="columns" :rows="logs">
          <template #action="{ row }">{{ actionLabel(row.action) }}</template>
        </SuperadminTable>

        <div v-if="totalPages > 1" class="aud__pager">
          <BaseButton variant="outline" size="sm" :disabled="page === 0" @click="changePage(page - 1)">
            {{ $t("superadmin.users.previous") }}
          </BaseButton>
          <span>{{ $t("superadmin.users.page", { current: page + 1, total: totalPages }) }}</span>
          <BaseButton variant="outline" size="sm" :disabled="page + 1 >= totalPages" @click="changePage(page + 1)">
            {{ $t("superadmin.users.next") }}
          </BaseButton>
        </div>
      </template>
    </template>
  </div>
</template>

<script>
import { fetchAuditLogs } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

// action 机器码 → i18n 键；后端新增动作码时缺失映射则回退展示原码。
const ACTION_KEYS = {
  "user.disable": "userDisable",
  "user.enable": "userEnable",
  "admin.promote": "adminPromote",
  "admin.revoke": "adminRevoke",
  "project.approve": "projectApprove",
  "project.reject": "projectReject",
  "outcome.approve": "outcomeApprove",
  "outcome.reject": "outcomeReject",
  "project.online": "projectOnline",
  "project.offline": "projectOffline",
  "project.map-config": "projectMapConfig",
  "governance.dispose-user": "governanceDisposeUser",
  "governance.dispose-content": "governanceDisposeContent",
  "alert.acknowledge": "alertAcknowledge",
  "alert.silence": "alertSilence",
  "alert.fire": "alertFire",
  "login-lock.unlock": "loginLockUnlock",
  "governance.allowlist-user": "governanceAllowlistUser",
  "governance.remove-allowlist-user": "governanceRemoveAllowlistUser",
};

export default {
  name: "AuditLog",
  components: { HeadingSeparator, BaseButton, BaseEmpty, BaseLoading, SuperadminTable },
  data() {
    return { logs: [], page: 0, totalPages: 0, loading: true, loadFailed: false };
  },
  computed: {
    columns() {
      return [
        { key: "actor", label: this.$t("superadmin.audit.colActor") },
        { key: "action", label: this.$t("superadmin.audit.colAction") },
        { key: "target", label: this.$t("superadmin.audit.colTarget") },
        { key: "at", label: this.$t("superadmin.audit.colTime") },
        { key: "ip", label: this.$t("superadmin.audit.colIp"), align: "right" },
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
        const result = await fetchAuditLogs({ page: this.page, size: 50 });
        this.logs = result.items;
        this.totalPages = result.totalPages;
      } catch (e) {
        this.loadFailed = true;
        this.$notify(this.$t("superadmin.common.loadFailed"));
      } finally {
        this.loading = false;
      }
    },
    changePage(page) {
      this.page = page;
      this.load();
    },
    actionLabel(action) {
      const key = ACTION_KEYS[action];
      return key ? this.$t(`superadmin.audit.actions.${key}`) : action;
    },
  },
};
</script>

<style scoped>
.aud__main {
  max-width: 60rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.aud__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.aud__note {
  margin-top: 0.6rem;
  margin-bottom: 1.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.aud__pager {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 0.8rem;
  margin-top: 1.3rem;
  font-size: 0.82rem;
}
</style>
