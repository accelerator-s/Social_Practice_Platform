<!-- 用户详情：单个用户的基础信息只读展示，含启用/禁用动作。
     数据读本地 seed，动作仅改内存，刷新后还原。 -->
<template>
  <div class="ud__main">
    <router-link class="ud__back" :to="$loc({ name: $routes.superadmin.users.list })">
      {{ $t("superadmin.users.back") }}
    </router-link>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />

    <BaseEmpty v-else-if="!user" :text="$t('superadmin.users.notFound')" icon="users" />

    <template v-else>
      <HeadingSeparator :caption="$t('superadmin.users.detailTitle')" />
      <div class="ud__head">
        <h1 class="ud__title">{{ user.name }}</h1>
        <BaseTag :variant="user.status === 'active' ? 'surface' : 'solid'">
          {{ user.status === "active" ? $t("superadmin.users.statusActive") : $t("superadmin.users.statusDisabled") }}
        </BaseTag>
      </div>

      <dl class="ud__meta">
        <div><dt>{{ $t("superadmin.users.colEmail") }}</dt><dd>{{ user.email }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colRole") }}</dt><dd>{{ roleLabel(user.role) }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colJoinedAt") }}</dt><dd>{{ user.joinedAt }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colLastActive") }}</dt><dd>{{ user.lastActive }}</dd></div>
      </dl>

      <div class="ud__actions">
        <BaseButton variant="outline" @click="toggle">
          {{ user.status === "active" ? $t("superadmin.users.disable") : $t("superadmin.users.enable") }}
        </BaseButton>
      </div>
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
import { fetchUser } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const ROLE_KEYS = { superadmin: "roleSuperadmin", admin: "roleAdmin", student: "roleStudent" };

export default {
  name: "UserDetail",
  components: { HeadingSeparator, BaseTag, BaseButton, BaseDialog, BaseEmpty, BaseLoading },
  data() {
    return { user: null, loading: true, showResult: false, resultBody: "" };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.user = await fetchUser(this.$route.params.userId);
      this.loading = false;
    },
    roleLabel(role) {
      const key = ROLE_KEYS[role];
      return key ? this.$t(`superadmin.users.${key}`) : role;
    },
    toggle() {
      this.user.status = this.user.status === "active" ? "disabled" : "active";
      this.resultBody =
        this.user.status === "active"
          ? this.$t("superadmin.users.resultEnabled")
          : this.$t("superadmin.users.resultDisabled");
      this.showResult = true;
    },
  },
};
</script>

<style scoped>
.ud__main {
  max-width: 44rem;
  margin: 0 auto;
  padding: 2rem 2rem 4rem;
}
.ud__back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 1.4rem;
}
.ud__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.ud__head {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.ud__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.ud__meta {
  margin-top: 1.6rem;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr));
  gap: 1rem;
}
.ud__meta dt {
  font-size: 0.74rem;
  opacity: 0.55;
}
.ud__meta dd {
  font-size: 0.92rem;
  margin-top: 0.25rem;
}
.ud__actions {
  margin-top: 2rem;
}
</style>
