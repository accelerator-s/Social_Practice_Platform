<template>
  <div class="adm__main">
    <HeadingSeparator :caption="$t('superadmin.admins.caption')" />
    <h1 class="adm__title">{{ $t("superadmin.admins.title") }}</h1>

    <section class="adm__section">
      <h2>{{ $t("superadmin.admins.appointTitle") }}</h2>
      <form class="adm__search" @submit.prevent="searchCandidates()">
        <input v-model.trim="query" type="search" maxlength="160" :aria-label="$t('superadmin.admins.searchPlaceholder')" :placeholder="$t('superadmin.admins.searchPlaceholder')" required />
        <BaseButton type="submit" size="sm" :disabled="searching || saving || !query">{{ $t("superadmin.admins.search") }}</BaseButton>
      </form>
      <BaseLoading v-if="searching" :text="$t('superadmin.common.loading')" />
      <OpsLoadError v-else-if="searchFailed" @retry="loadCandidates" />
      <BaseEmpty v-else-if="searched && !candidates.length" :text="$t('superadmin.admins.noCandidates')" icon="users" />
      <ul v-else-if="candidates.length" class="adm__candidates">
        <li v-for="user in candidates" :key="user.id">
          <div>
            <strong>{{ user.name || "#" + user.id }}</strong>
            <span class="adm__email">{{ user.email }}</span>
            <OpsTag v-if="user.status !== 'active'" status="disabled">{{ $t("superadmin.users.statusDisabled") }}</OpsTag>
            <OpsTag v-else-if="!user.emailVerified" status="pending">{{ $t("superadmin.admins.unverified") }}</OpsTag>
          </div>
          <BaseButton
            size="sm"
            :disabled="saving || user.status !== 'active' || !user.emailVerified"
            @click="appoint(user)"
          >{{ $t("superadmin.admins.appoint") }}</BaseButton>
        </li>
      </ul>
      <BasePagination v-if="!searching && !searchFailed" :page="page" :total="total" :page-size="10" @change="searchCandidates" />
    </section>

    <section class="adm__section">
      <h2>{{ $t("superadmin.admins.currentTitle") }}</h2>
      <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
      <OpsLoadError v-else-if="loadFailed" @retry="loadAdmins" />
      <BaseEmpty v-else-if="!admins.length" :text="$t('superadmin.admins.empty')" icon="users" />
      <SuperadminTable v-else :columns="columns" :rows="admins">
        <template #name="{ row }">
          <router-link :to="$loc({ name: $routes.superadmin.users.detail, params: { userId: row.id } })">{{ row.name || "#" + row.id }}</router-link>
        </template>
        <template #status="{ row }">
          <OpsTag :status="row.status">
            {{ row.status === "active" ? $t("superadmin.users.statusActive") : $t("superadmin.users.statusDisabled") }}
          </OpsTag>
        </template>
        <template #action="{ row }">
          <BaseButton variant="outline" size="sm" :disabled="saving || searching" @click="revoke(row)">
            {{ $t("superadmin.admins.revoke") }}
          </BaseButton>
        </template>
      </SuperadminTable>
    </section>
  </div>
</template>

<script>
import { fetchAdmins, fetchUsers, promoteAdmin, revokeAdmin } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import OpsTag from "../../components/feedback/OpsTag.vue";
import BasePagination from "@shared/components/ui/BasePagination.vue";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

export default {
  name: "AdminManagement",
  components: { HeadingSeparator, BaseButton, BaseEmpty, BaseLoading, OpsTag, BasePagination, OpsLoadError, SuperadminTable },
  data() {
    return {
      admins: [], candidates: [], query: "", appliedQuery: "", page: 1, total: 0,
      loading: true, searching: false, saving: false, searched: false, loadFailed: false, searchFailed: false,
    };
  },
  computed: {
    columns() {
      return [
        { key: "name", label: this.$t("superadmin.users.colName"), wrap: true },
        { key: "email", label: this.$t("superadmin.users.colEmail"), wrap: true },
        { key: "status", label: this.$t("superadmin.users.colStatus"), align: "center" },
        { key: "joinedAt", label: this.$t("superadmin.users.colJoinedAt"), wrap: true },
        { key: "action", label: this.$t("superadmin.users.colAction"), align: "center" },
      ];
    },
  },
  created() { this.loadAdmins(); },
  methods: {
    async loadAdmins() {
      this.loading = true;
      this.loadFailed = false;
      try { this.admins = await fetchAdmins(); }
      catch (error) { this.loadFailed = true; }
      finally { this.loading = false; }
    },
    searchCandidates(page = null) {
      if (this.searching || this.saving) return;
      if (page === null) {
        if (!this.query) return;
        this.appliedQuery = this.query;
      }
      this.page = page || 1;
      this.loadCandidates();
    },
    async loadCandidates() {
      this.searching = true;
      this.searchFailed = false;
      try {
        const result = await fetchUsers({ query: this.appliedQuery, role: "student", page: this.page - 1, size: 10 });
        if (this.page > 1 && this.page > result.totalPages) {
          this.page = Math.max(1, result.totalPages);
          return await this.loadCandidates();
        }
        this.candidates = result.items;
        this.total = result.totalElements;
        this.searched = true;
      } catch (error) { this.searchFailed = true; }
      finally { this.searching = false; }
    },
    appoint(user) { return this.changeRole(user, true); },
    revoke(user) { return this.changeRole(user, false); },
    async changeRole(user, appoint) {
      if (this.saving || this.searching) return;
      const message = this.$t(appoint ? "superadmin.admins.confirmAppoint" : "superadmin.admins.confirmRevoke",
        { name: user.name || "#" + user.id, email: user.email });
      if (!await this.$confirm(message)) return;
      this.saving = true;
      try {
        await (appoint ? promoteAdmin(user.id) : revokeAdmin(user.id));
        await Promise.all([this.loadAdmins(), this.searched && this.loadCandidates()]);
      } catch (error) {
        this.$notify(this.$t("superadmin.common.actionFailed"));
      } finally {
        this.saving = false;
      }
    },
  },
};
</script>

<style scoped>
.adm__main { max-width: 64rem; margin: 0 auto; padding: var(--page-heading-gap) 2rem 4rem; }
.adm__title { font-weight: 700; font-size: 2.2rem; margin-top: 0.6rem; }
.adm__section { margin-top: 1.2rem; }
.adm__section + .adm__section { margin-top: 2rem; padding-top: 1.2rem; border-top: 1px solid var(--border); }
.adm__section h2 { font-size: 1.05rem; margin-bottom: 0.9rem; }
.adm__search { display: flex; gap: 0.6rem; max-width: 38rem; }
.adm__search input { flex: 1; min-width: 0; padding: 0.55rem 0.7rem; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); color: var(--ink); }
.adm__candidates { list-style: none; margin-top: 0.8rem; max-width: 38rem; }
.adm__candidates li { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: 0.75rem 0; border-bottom: 1px solid var(--border); }
.adm__email { display: block; margin: 0.2rem 0; font-size: 0.78rem; color: var(--ink-secondary); }
.adm__candidates li > div { min-width: 0; overflow-wrap: anywhere; }
.adm__section a { color: var(--pencil); }
.adm__search input:focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
@media (max-width: 40rem) { .adm__main { padding: var(--page-heading-gap) 1rem 3rem; } }
</style>
