<!-- 用户管理：用户列表，含启用/禁用与查看详情。
     数据读本地 seed，启用/禁用仅改内存，刷新后还原。 -->
<template>
  <div class="usr__main">
    <HeadingSeparator :caption="$t('superadmin.users.caption')" />
    <h1 class="usr__title">{{ $t("superadmin.users.title") }}</h1>
    <p class="usr__note">{{ $t("superadmin.users.note") }}</p>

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
          <BaseButton variant="outline" size="sm" @click="toggle(row)">
            {{ row.status === "active" ? $t("superadmin.users.disable") : $t("superadmin.users.enable") }}
          </BaseButton>
        </template>
      </SuperadminTable>
    </template>

    <BaseDialog :open="showResult" :title="$t('superadmin.users.resultTitle')" size="sm" @close="showResult = false">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="showResult = false">{{ $t("superadmin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchUsers } from "@shared/data/superadmin.js";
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
    return { users: [], loading: true, showResult: false, resultBody: "" };
  },
  computed: {
    columns() {
      return [
        { key: "name", label: this.$t("superadmin.users.colName") },
        { key: "email", label: this.$t("superadmin.users.colEmail") },
        { key: "role", label: this.$t("superadmin.users.colRole") },
        { key: "status", label: this.$t("superadmin.users.colStatus") },
        { key: "lastActive", label: this.$t("superadmin.users.colLastActive") },
        { key: "action", label: this.$t("superadmin.users.colAction"), align: "right" },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.users = await fetchUsers();
      this.loading = false;
    },
    roleLabel(role) {
      const key = ROLE_KEYS[role];
      return key ? this.$t(`superadmin.users.${key}`) : role;
    },
    toggle(u) {
      u.status = u.status === "active" ? "disabled" : "active";
      this.resultBody =
        u.status === "active"
          ? this.$t("superadmin.users.resultEnabled")
          : this.$t("superadmin.users.resultDisabled");
      this.showResult = true;
    },
    open(u) {
      this.$router.push(this.$loc({ name: this.$routes.superadmin.users.detail, params: { userId: u.id } }));
    },
  },
};
</script>

<style scoped>
.usr__main {
  max-width: 60rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.usr__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.usr__note {
  margin-top: 0.6rem;
  margin-bottom: 1.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.usr__link {
  font: inherit;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--ink);
  cursor: pointer;
}
.usr__link:hover {
  color: var(--pencil);
}
</style>
