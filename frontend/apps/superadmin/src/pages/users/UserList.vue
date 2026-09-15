<template>
  <div class="usr__main">
    <HeadingSeparator :caption="$t('superadmin.users.caption')" />
    <h1 class="usr__title">{{ $t("superadmin.users.title") }}</h1>
    <p class="usr__note">{{ $t("superadmin.users.note") }}</p>

    <form class="usr__filters" @submit.prevent="applyFilters">
      <input v-model.trim="filters.query" type="search" :placeholder="$t('superadmin.users.searchPlaceholder')" />
      <select v-model="filters.role" :aria-label="$t('superadmin.users.filterRole')">
        <option value="">{{ $t("superadmin.users.allRoles") }}</option>
        <option value="student">{{ roleLabel("student") }}</option>
        <option value="admin">{{ roleLabel("admin") }}</option>
        <option value="superadmin">{{ roleLabel("superadmin") }}</option>
      </select>
      <select v-model="filters.status" :aria-label="$t('superadmin.users.filterStatus')">
        <option value="">{{ $t("superadmin.users.allStatuses") }}</option>
        <option value="active">{{ $t("superadmin.users.statusActive") }}</option>
        <option value="disabled">{{ $t("superadmin.users.statusDisabled") }}</option>
      </select>
      <BaseButton type="submit" size="sm">{{ $t("superadmin.users.search") }}</BaseButton>
    </form>

    <p v-if="error" class="usr__error">{{ error }}</p>
    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />

    <template v-else>
      <BaseEmpty v-if="!users.length" :text="$t('superadmin.users.empty')" icon="users" />
      <SuperadminTable v-else :columns="columns" :rows="users">
        <template #name="{ row }">
          <button class="usr__link" type="button" @click="open(row)">{{ row.name }}</button>
        </template>
        <template #role="{ row }">{{ roleLabel(row.role) }}</template>
        <template #status="{ row }">
          <BaseTag :variant="row.status === 'active' ? 'surface' : 'solid'">
            {{ row.status === "active" ? $t("superadmin.users.statusActive") : $t("superadmin.users.statusDisabled") }}
          </BaseTag>
        </template>
        <template #action="{ row }">
          <BaseButton
            v-if="row.role !== 'superadmin'"
            variant="outline"
            size="sm"
            @click="toggle(row)"
          >
            {{ row.status === "active" ? $t("superadmin.users.disable") : $t("superadmin.users.enable") }}
          </BaseButton>
        </template>
      </SuperadminTable>

      <div v-if="totalPages > 1" class="usr__pager">
        <BaseButton variant="outline" size="sm" :disabled="page === 0" @click="changePage(page - 1)">
          {{ $t("superadmin.users.previous") }}
        </BaseButton>
        <span>{{ $t("superadmin.users.page", { current: page + 1, total: totalPages }) }}</span>
        <BaseButton variant="outline" size="sm" :disabled="page + 1 >= totalPages" @click="changePage(page + 1)">
          {{ $t("superadmin.users.next") }}
        </BaseButton>
      </div>
    </template>

    <BaseDialog :open="!!pendingDisable" :title="$t('superadmin.users.disableTitle')" size="sm" @close="closeDisable">
      <p>{{ $t("superadmin.users.disableHint", { name: pendingDisable && pendingDisable.name }) }}</p>
      <textarea v-model.trim="disableReason" class="usr__reason" rows="4" maxlength="200"></textarea>
      <p v-if="dialogError" class="usr__error">{{ dialogError }}</p>
      <template #footer>
        <BaseButton variant="outline" @click="closeDisable">{{ $t("superadmin.users.cancel") }}</BaseButton>
        <BaseButton :disabled="saving" @click="confirmDisable">{{ $t("superadmin.users.confirmDisable") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchUsers, updateUserStatus } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

const ROLE_KEYS = { superadmin: "roleSuperadmin", admin: "roleAdmin", student: "roleStudent" };

export default {
  name: "UserList",
  components: { HeadingSeparator, BaseTag, BaseButton, BaseDialog, BaseEmpty, BaseLoading, SuperadminTable },
  data() {
    return {
      users: [], filters: { query: "", role: "", status: "" },
      page: 0, totalPages: 0, loading: true, saving: false, error: "",
      pendingDisable: null, disableReason: "", dialogError: "",
      loadSequence: 0,
    };
  },
  computed: {
    columns() {
      return [
        { key: "name", label: this.$t("superadmin.users.colName") },
        { key: "email", label: this.$t("superadmin.users.colEmail") },
        { key: "role", label: this.$t("superadmin.users.colRole") },
        { key: "status", label: this.$t("superadmin.users.colStatus") },
        { key: "joinedAt", label: this.$t("superadmin.users.colJoinedAt") },
        { key: "action", label: this.$t("superadmin.users.colAction"), align: "right" },
      ];
    },
  },
  created() { this.load(); },
  methods: {
    async load() {
      const sequence = ++this.loadSequence;
      this.loading = true;
      this.error = "";
      try {
        const result = await fetchUsers({ ...this.filters, page: this.page, size: 20 });
        if (sequence !== this.loadSequence) return;
        this.users = result.items;
        this.totalPages = result.totalPages;
      } catch (error) {
        if (sequence !== this.loadSequence) return;
        this.error = this.$t("superadmin.common.loadFailed");
      } finally {
        if (sequence === this.loadSequence) this.loading = false;
      }
    },
    applyFilters() { this.page = 0; this.load(); },
    changePage(page) { this.page = page; this.load(); },
    roleLabel(role) {
      const key = ROLE_KEYS[role];
      return key ? this.$t(`superadmin.users.${key}`) : role;
    },
    async toggle(user) {
      if (user.status === "active") {
        this.pendingDisable = user;
        this.disableReason = "";
        this.dialogError = "";
        return;
      }
      await this.setStatus(user, "active", "");
    },
    async setStatus(user, status, reason) {
      this.saving = true;
      this.error = "";
      try {
        const updated = await updateUserStatus(user.id, status, reason);
        Object.assign(user, updated);
        this.closeDisable();
      } catch (error) {
        if (this.pendingDisable) this.dialogError = this.$t("superadmin.common.actionFailed");
        else this.error = this.$t("superadmin.common.actionFailed");
      } finally {
        this.saving = false;
      }
    },
    confirmDisable() {
      if (!this.disableReason || this.disableReason.length < 5) {
        this.dialogError = this.$t("superadmin.users.reasonRequired");
        return;
      }
      this.setStatus(this.pendingDisable, "disabled", this.disableReason);
    },
    closeDisable() {
      this.pendingDisable = null;
      this.disableReason = "";
      this.dialogError = "";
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
.usr__note { margin: 0.6rem 0 1.4rem; font-size: 0.85rem; opacity: 0.65; line-height: 1.6; }
.usr__filters { display: grid; grid-template-columns: minmax(12rem, 1fr) 10rem 10rem auto; gap: 0.6rem; margin-bottom: 1.2rem; }
.usr__filters input, .usr__filters select, .usr__reason { width: 100%; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); color: var(--ink); padding: 0.55rem 0.7rem; font: inherit; transition: border-color 0.18s, box-shadow 0.18s; }
.usr__filters input:focus, .usr__filters select:focus, .usr__reason:focus { outline: none; border-color: var(--pencil); box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent); }
.usr__link { font: inherit; padding: 0; border: none; background: transparent; color: var(--ink); cursor: pointer; transition: color 0.18s ease, transform 0.16s ease; }
.usr__link:hover { color: var(--pencil); transform: translateX(2px); }
.usr__link:active { transform: translateX(0); }
.usr__pager { display: flex; justify-content: center; align-items: center; gap: 0.8rem; margin-top: 1.3rem; font-size: 0.82rem; }
.usr__reason { margin-top: 0.8rem; resize: vertical; }
.usr__error { color: var(--danger); font-size: 0.84rem; margin: 0.6rem 0; }
@media (max-width: 48rem) { .usr__main { padding: var(--page-heading-gap) 1rem 3rem; } .usr__filters { grid-template-columns: 1fr 1fr; } .usr__filters input { grid-column: 1 / -1; } }
</style>
