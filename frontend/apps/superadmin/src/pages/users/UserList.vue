<template>
  <div class="usr__main">
    <HeadingSeparator :caption="$t('superadmin.users.caption')" />
    <h1 class="usr__title">{{ $t("superadmin.users.title") }}</h1>

    <form class="usr__filters" @submit.prevent="applyFilters">
      <input v-model.trim="filters.query" type="search" maxlength="160" :aria-label="$t('superadmin.users.searchPlaceholder')" :placeholder="$t('superadmin.users.searchPlaceholder')" />
      <BaseSelect v-model="filters.role" class="usr__filter" :options="roleOptions" :aria-label="$t('superadmin.users.filterRole')" />
      <BaseSelect v-model="filters.status" class="usr__filter" :options="statusOptions" :aria-label="$t('superadmin.users.filterStatus')" />
      <BaseButton type="submit" size="sm">{{ $t("superadmin.users.search") }}</BaseButton>
      <BaseButton variant="outline" size="sm" @click="reset">{{ $t("superadmin.common.reset") }}</BaseButton>
    </form>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />

    <OpsLoadError v-else-if="loadFailed" @retry="load" />
    <template v-else>
      <p class="usr__count" role="status">{{ $t("superadmin.common.count", { count: total }) }}</p>
      <BaseEmpty v-if="!users.length" :text="$t('superadmin.users.empty')" icon="users" />
      <SuperadminTable v-else :columns="columns" :rows="users">
        <template #name="{ row }">
          <button class="usr__link" type="button" @click="open(row)">{{ row.name || "#" + row.id }}</button>
        </template>
        <template #role="{ row }">{{ roleLabel(row.role) }}</template>
        <template #status="{ row }">
          <OpsTag :status="row.status">
            {{ row.status === "active" ? $t("superadmin.users.statusActive") : $t("superadmin.users.statusDisabled") }}
          </OpsTag>
        </template>
        <template #action="{ row }">
          <BaseButton
            v-if="row.role !== 'superadmin'"
            variant="outline"
            size="sm"
            @click="pendingUser = row"
          >
            {{ row.status === "active" ? $t("superadmin.users.disable") : $t("superadmin.users.enable") }}
          </BaseButton>
        </template>
      </SuperadminTable>

      <BasePagination :page="page + 1" :total="total" :page-size="20" @change="changePage" />
    </template>

    <AccountStatusDialog :user="pendingUser" @close="pendingUser = null" @saved="onSaved" />
  </div>
</template>

<script>
import BasePagination from "@shared/components/ui/BasePagination.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import { fetchUsers } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import OpsTag from "../../components/feedback/OpsTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import AccountStatusDialog from "../../components/users/AccountStatusDialog.vue";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

const ROLE_KEYS = { superadmin: "roleSuperadmin", admin: "roleAdmin", student: "roleStudent" };

export default {
  name: "UserList",
  components: { HeadingSeparator, OpsTag, BaseButton, BaseSelect, AccountStatusDialog, OpsLoadError, BaseEmpty, BaseLoading, BasePagination, SuperadminTable },
  data() {
    return {
      users: [], filters: { query: "", role: "", status: "" },
      applied: {}, page: 0, total: 0, loading: true, loadFailed: false,
      pendingUser: null, loadSequence: 0,
    };
  },
  computed: {
    roleOptions() {
      return [
        { value: "", label: this.$t("superadmin.users.allRoles") },
        ...["student", "admin", "superadmin"].map((role) => ({ value: role, label: this.roleLabel(role) })),
      ];
    },
    statusOptions() {
      return [
        { value: "", label: this.$t("superadmin.users.allStatuses") },
        { value: "active", label: this.$t("superadmin.users.statusActive") },
        { value: "disabled", label: this.$t("superadmin.users.statusDisabled") },
      ];
    },
    columns() {
      return [
        { key: "name", label: this.$t("superadmin.users.colName"), wrap: true },
        { key: "email", label: this.$t("superadmin.users.colEmail"), wrap: true },
        { key: "role", label: this.$t("superadmin.users.colRole") },
        { key: "status", label: this.$t("superadmin.users.colStatus"), align: "center" },
        { key: "joinedAt", label: this.$t("superadmin.users.colJoinedAt"), wrap: true },
        { key: "action", label: this.$t("superadmin.users.colAction"), align: "center" },
      ];
    },
  },
  created() { this.load(); },
  methods: {
    async load() {
      const sequence = ++this.loadSequence;
      this.loading = true;
      this.loadFailed = false;
      try {
        const result = await fetchUsers({ ...this.applied, page: this.page, size: 20 });
        if (sequence !== this.loadSequence) return;
        this.total = result.totalElements;
        if (this.page > 0 && this.page >= result.totalPages) {
          this.page = Math.max(0, result.totalPages - 1);
          return this.load();
        }
        this.users = result.items;
      } catch (error) {
        if (sequence !== this.loadSequence) return;
        this.loadFailed = true;
      } finally {
        if (sequence === this.loadSequence) this.loading = false;
      }
    },
    applyFilters() { this.applied = { ...this.filters }; this.page = 0; this.load(); },
    reset() {
      this.filters = { query: "", role: "", status: "" };
      this.applyFilters();
    },
    changePage(page) { this.page = page - 1; this.load(); },
    roleLabel(role) {
      const key = ROLE_KEYS[role];
      return key ? this.$t(`superadmin.users.${key}`) : role;
    },
    onSaved() {
      this.pendingUser = null;
      // 状态变更可能使该用户离开筛选结果，重新核对总数和末页。
      this.load();
    },
    open(user) {
      this.$router.push(this.$loc({ name: this.$routes.superadmin.users.detail, params: { userId: user.id } }));
    },
  },
};
</script>

<style scoped>
.usr__main { max-width: 64rem; margin: 0 auto; padding: var(--page-heading-gap) 2rem 4rem; }
.usr__title { font-weight: 700; font-size: 2.2rem; margin-top: 0.6rem; }
.usr__filters { display: grid; grid-template-columns: minmax(0, 1fr) 9rem 9rem auto auto; gap: 0.6rem; margin: 1.2rem 0; }
.usr__filters input { width: 100%; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); color: var(--ink); padding: 0.55rem 0.7rem; font: inherit; transition: border-color 0.18s, box-shadow 0.18s; }
.usr__filters input:focus { outline: none; border-color: var(--pencil); box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent); }
.usr__filter { min-width: 0; }
.usr__filter >>> .base-select__trigger { padding: 0.55rem 0.7rem; }
.usr__link { max-width: 100%; overflow-wrap: anywhere; font: inherit; padding: 0; border: none; background: transparent; color: var(--ink); cursor: pointer; transition: color 0.18s ease, transform 0.16s ease; }
.usr__link:hover { color: var(--pencil); transform: translateX(2px); }
.usr__link:active { transform: translateX(0); }
.usr__count { font-size: 0.82rem; color: var(--ink-secondary); margin-bottom: 0.7rem; }
@media (max-width: 65rem) {
  .usr__main { padding: var(--page-heading-gap) 1rem 3rem; }
  .usr__filters { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .usr__filters input { grid-column: 1 / -1; }
}
</style>
