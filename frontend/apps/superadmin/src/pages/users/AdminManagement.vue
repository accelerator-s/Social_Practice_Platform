<template>
  <div class="adm__main">
    <HeadingSeparator :caption="$t('superadmin.admins.caption')" />
    <h1 class="adm__title">{{ $t("superadmin.admins.title") }}</h1>
    <p class="adm__note">{{ $t("superadmin.admins.note") }}</p>

    <section class="adm__section">
      <h2>{{ $t("superadmin.admins.appointTitle") }}</h2>
      <form class="adm__search" @submit.prevent="searchCandidates">
        <input v-model.trim="query" type="search" :placeholder="$t('superadmin.admins.searchPlaceholder')" required />
        <BaseButton type="submit" size="sm">{{ $t("superadmin.admins.search") }}</BaseButton>
      </form>
      <BaseLoading v-if="searching" :text="$t('superadmin.common.loading')" />
      <ul v-else-if="candidates.length" class="adm__candidates">
        <li v-for="user in candidates" :key="user.id">
          <div><strong>{{ user.name }}</strong><span>{{ user.email }}</span></div>
          <BaseButton
            size="sm"
            :disabled="saving || user.status !== 'active' || !user.emailVerified"
            @click="appoint(user)"
          >{{ $t("superadmin.admins.appoint") }}</BaseButton>
        </li>
      </ul>
    </section>

    <section class="adm__section">
      <h2>{{ $t("superadmin.admins.currentTitle") }}</h2>
      <p v-if="error" class="adm__error">{{ error }}</p>
      <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
      <BaseEmpty v-else-if="!admins.length" :text="$t('superadmin.admins.empty')" icon="users" />
      <SuperadminTable v-else :columns="columns" :rows="admins">
        <template #status="{ row }">
          <BaseTag :variant="row.status === 'active' ? 'surface' : 'solid'">
            {{ row.status === "active" ? $t("superadmin.users.statusActive") : $t("superadmin.users.statusDisabled") }}
          </BaseTag>
        </template>
        <template #action="{ row }">
          <BaseButton variant="outline" size="sm" :disabled="saving" @click="revoke(row)">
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
import BaseTag from "@shared/components/ui/BaseTag.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

export default {
  name: "AdminManagement",
  components: { HeadingSeparator, BaseButton, BaseEmpty, BaseLoading, BaseTag, SuperadminTable },
  data() { return { admins: [], candidates: [], query: "", loading: true, searching: false, saving: false, error: "" }; },
  computed: {
    columns() {
      return [
        { key: "name", label: this.$t("superadmin.users.colName") },
        { key: "email", label: this.$t("superadmin.users.colEmail") },
        { key: "status", label: this.$t("superadmin.users.colStatus") },
        { key: "joinedAt", label: this.$t("superadmin.users.colJoinedAt") },
        { key: "action", label: this.$t("superadmin.users.colAction"), align: "right" },
      ];
    },
  },
  created() { this.loadAdmins(); },
  methods: {
    async loadAdmins() {
      this.loading = true;
      this.error = "";
      try { this.admins = await fetchAdmins(); }
      catch (error) { this.error = this.$t("superadmin.common.loadFailed"); }
      finally { this.loading = false; }
    },
    async searchCandidates() {
      this.searching = true;
      this.error = "";
      try {
        const result = await fetchUsers({ query: this.query, role: "student", page: 0, size: 20 });
        this.candidates = result.items;
      } catch (error) { this.error = this.$t("superadmin.common.loadFailed"); }
      finally { this.searching = false; }
    },
    async appoint(user) {
      this.saving = true;
      try {
        await promoteAdmin(user.id);
        this.candidates = this.candidates.filter((item) => item.id !== user.id);
        await this.loadAdmins();
      } catch (error) { this.error = this.$t("superadmin.common.actionFailed"); }
      finally { this.saving = false; }
    },
    async revoke(user) {
      this.saving = true;
      try {
        await revokeAdmin(user.id);
        this.admins = this.admins.filter((item) => item.id !== user.id);
      } catch (error) { this.error = this.$t("superadmin.common.actionFailed"); }
      finally { this.saving = false; }
    },
  },
};
</script>

<style scoped>
.adm__main { max-width: 64rem; margin: 0 auto; padding: var(--page-heading-gap) 2rem 4rem; }
.adm__title { font-weight: 700; font-size: 2.2rem; margin-top: 0.6rem; }
.adm__note { margin-top: 0.6rem; font-size: 0.85rem; opacity: 0.65; }
.adm__section { margin-top: 2rem; padding-top: 1.2rem; border-top: 1px solid var(--border); }
.adm__section h2 { font-size: 1.05rem; margin-bottom: 0.9rem; }
.adm__search { display: flex; gap: 0.6rem; max-width: 38rem; }
.adm__search input { flex: 1; min-width: 0; padding: 0.55rem 0.7rem; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); color: var(--ink); }
.adm__candidates { list-style: none; margin-top: 0.8rem; max-width: 38rem; }
.adm__candidates li { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: 0.75rem 0; border-bottom: 1px solid var(--border); }
.adm__candidates span { display: block; margin-top: 0.2rem; font-size: 0.78rem; opacity: 0.65; }
.adm__error { color: var(--danger); font-size: 0.84rem; margin-bottom: 0.7rem; }
@media (max-width: 40rem) { .adm__main { padding: var(--page-heading-gap) 1rem 3rem; } }
</style>
