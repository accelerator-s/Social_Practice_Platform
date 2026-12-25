<template>
  <div class="aud__main">
    <HeadingSeparator :caption="$t('superadmin.audit.caption')" />
    <h1 class="aud__title">{{ $t("superadmin.audit.title") }}</h1>

    <form class="aud__filters" @submit.prevent="search">
      <input v-model.trim="query" type="search" maxlength="160" :aria-label="$t('superadmin.audit.placeholder')" :placeholder="$t('superadmin.audit.placeholder')" />
      <BaseSelect v-model="action" class="aud__action" :options="actionOptions" :aria-label="$t('superadmin.audit.colAction')" />
      <BaseButton type="submit" size="sm">{{ $t("superadmin.users.search") }}</BaseButton>
      <BaseButton variant="outline" size="sm" @click="reset">{{ $t("superadmin.common.reset") }}</BaseButton>
    </form>
    <div v-if="targetUserId" class="aud__scope">
      <router-link :to="$loc({ name: $routes.superadmin.users.detail, params: { userId: targetUserId } })">
        {{ $t("superadmin.audit.forUser", { id: targetUserId }) }}
      </router-link>
    </div>
    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed" @retry="load" />
    <BaseEmpty v-else-if="!logs.length" :text="$t('superadmin.audit.empty')" icon="clipboard" />
    <template v-else>
      <p class="aud__count" role="status">{{ $t("superadmin.common.count", { count: total }) }}</p>
      <SuperadminTable :columns="columns" :rows="logs">
        <template #actor="{ row }">
          <span>{{ row.actor }}<small v-if="row.actorId"> #{{ row.actorId }}</small></span>
        </template>
        <template #action="{ row }">{{ actionLabel(row.action) }}</template>
        <template #target="{ row }">
          <div class="aud__target">
            <router-link v-if="row.targetType === 'user' && isId(row.targetId)" :to="$loc({ name: $routes.superadmin.users.detail, params: { userId: row.targetId } })">
              {{ row.target }} · #{{ row.targetId }}
            </router-link>
            <span v-else>{{ row.target }}<small v-if="row.targetId && row.target !== row.targetType + '#' + row.targetId"> · {{ row.targetId }}</small></span>
            <small v-if="row.detail" class="aud__detail">{{ row.detail }}</small>
          </div>
        </template>
        <template #ip="{ row }">{{ row.ip || "—" }}</template>
      </SuperadminTable>
      <BasePagination :page="page" :total="total" :page-size="20" @change="changePage" />
    </template>
  </div>
</template>

<script>
import { fetchAuditLogs } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BasePagination from "@shared/components/ui/BasePagination.vue";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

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
  "project.location-image": "projectLocationImage",
  "upload.rejected": "uploadRejected",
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
  components: { HeadingSeparator, BaseButton, BaseSelect, BaseEmpty, BaseLoading, BasePagination, OpsLoadError, SuperadminTable },
  data() {
    return {
      logs: [], page: 1, total: 0, loading: true, loadFailed: false, sequence: 0,
      action: "", query: "", applied: {}, actions: Object.keys(ACTION_KEYS),
    };
  },
  computed: {
    targetUserId() { return this.$route.query.targetUserId; },
    actionOptions() {
      return [
        { value: "", label: this.$t("superadmin.audit.allActions") },
        ...this.actions.map((code) => ({ value: code, label: this.actionLabel(code) })),
      ];
    },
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
  watch: {
    targetUserId: { immediate: true, handler() { this.search(); } },
  },
  methods: {
    isId(value) { return typeof value === "string" && /^[1-9]\d*$/.test(value); },
    search() {
      this.applied = { query: this.query, action: this.action, targetUserId: this.targetUserId };
      this.changePage(1);
    },
    reset() {
      this.action = "";
      this.query = "";
      if (this.targetUserId) this.$router.replace(this.$loc({ name: this.$routes.superadmin.audit }));
      else this.search();
    },
    async load() {
      const seq = ++this.sequence;
      this.loading = true;
      this.loadFailed = false;
      try {
        const result = await fetchAuditLogs({ ...this.applied, page: this.page - 1, size: 20 });
        if (seq !== this.sequence) return;
        this.logs = result.items;
        this.total = result.totalElements;
      } catch (error) {
        if (seq === this.sequence) this.loadFailed = true;
      } finally {
        if (seq === this.sequence) this.loading = false;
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
.aud__filters { display: flex; flex-wrap: wrap; gap: 0.6rem; margin-top: 1.2rem; }
.aud__filters input {
  padding: 0.55rem 0.7rem;
  background: var(--surface);
  color: var(--ink);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font: inherit;
  min-width: 0;
}
.aud__filters input { flex: 1 1 16rem; }
.aud__action { flex: 0 1 13rem; min-width: 0; }
.aud__action >>> .base-select__trigger { padding: 0.55rem 0.7rem; }
.aud__filters :focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
.aud__scope, .aud__count { margin: 0.8rem 0; font-size: 0.84rem; color: var(--ink-secondary); }
.aud__main a { color: var(--pencil); }
.aud__main small { color: var(--ink-secondary); font-size: 0.78rem; }
.aud__target { min-width: 9rem; max-width: 21rem; white-space: normal; overflow-wrap: anywhere; }
.aud__detail { display: block; margin-top: 0.25rem; }
@media (max-width: 40rem) {
  .aud__main { padding: var(--page-heading-gap) 1rem 3rem; }
  .aud__target { min-width: 0; }
  .aud__filters input { flex-basis: 100%; }
  .aud__action { flex: 1 1 7rem; }
}
</style>
