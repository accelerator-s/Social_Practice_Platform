<template>
  <div class="ud__main">
    <BaseBackLink class="ud__back" :to="$loc({ name: $routes.superadmin.users.list })">
      {{ $t("superadmin.users.back") }}
    </BaseBackLink>
    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed" @retry="load" />
    <BaseEmpty v-else-if="!user" :text="$t('superadmin.users.notFound')" icon="users" />
    <template v-else>
      <HeadingSeparator :caption="$t('superadmin.users.detailTitle')" />
      <div class="ud__head">
        <h1 class="ud__title">{{ user.name || "#" + user.id }}</h1>
        <BaseTag :variant="user.status === 'active' ? 'surface' : 'solid'">
          {{ user.status === "active" ? $t("superadmin.users.statusActive") : $t("superadmin.users.statusDisabled") }}
        </BaseTag>
      </div>
      <dl class="ud__meta">
        <div><dt>{{ $t("superadmin.users.identifier") }}</dt><dd>#{{ user.id }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colEmail") }}</dt><dd>{{ user.email }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colStudentId") }}</dt><dd>{{ user.studentId || "-" }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colRole") }}</dt><dd>{{ roleLabel(user.role) }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colJoinedAt") }}</dt><dd>{{ user.joinedAt }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colCollege") }}</dt><dd>{{ user.college || "-" }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colGrade") }}</dt><dd>{{ user.grade || "-" }}</dd></div>
        <div><dt>{{ $t("superadmin.users.colPhone") }}</dt><dd>{{ user.phone || "-" }}</dd></div>
        <div><dt>{{ $t("superadmin.users.emailVerified") }}</dt><dd>{{ user.emailVerified ? $t("superadmin.users.yes") : $t("superadmin.users.no") }}</dd></div>
      </dl>
      <section v-if="user.statusReason" class="ud__status-note">
        <strong>{{ $t("superadmin.users.statusReason") }}</strong>
        <p>{{ user.statusReason }}</p>
      </section>
      <div class="ud__actions">
        <BaseButton variant="outline" @click="viewHistory">{{ $t("superadmin.users.history") }}</BaseButton>
        <BaseButton v-if="user.role !== 'superadmin'" variant="outline" @click="pendingUser = user">
          {{ user.status === "active" ? $t("superadmin.users.disable") : $t("superadmin.users.enable") }}
        </BaseButton>
      </div>
    </template>

    <AccountStatusDialog :user="pendingUser" @close="pendingUser = null" @saved="onSaved" />
  </div>
</template>

<script>
import { fetchUser } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import AccountStatusDialog from "../../components/users/AccountStatusDialog.vue";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const ROLE_KEYS = { superadmin: "roleSuperadmin", admin: "roleAdmin", student: "roleStudent" };

export default {
  name: "UserDetail",
  components: { HeadingSeparator, BaseBackLink, BaseTag, BaseButton, AccountStatusDialog, OpsLoadError, BaseEmpty, BaseLoading },
  data() { return { user: null, loading: true, loadFailed: false, pendingUser: null, loadSequence: 0 }; },
  watch: {
    "$route.params.userId": { immediate: true, handler() { this.load(); } },
  },
  methods: {
    async load() {
      const sequence = ++this.loadSequence;
      this.pendingUser = null;
      this.loading = true;
      this.loadFailed = false;
      try {
        const user = await fetchUser(this.$route.params.userId);
        if (sequence === this.loadSequence) this.user = user;
      } catch (error) {
        if (sequence === this.loadSequence) this.loadFailed = true;
      } finally {
        if (sequence === this.loadSequence) this.loading = false;
      }
    },
    roleLabel(role) {
      const key = ROLE_KEYS[role];
      return key ? this.$t(`superadmin.users.${key}`) : role;
    },
    viewHistory() {
      this.$router.push(this.$loc({
        name: this.$routes.superadmin.audit, query: { targetUserId: String(this.user.id) },
      }));
    },
    onSaved(user) {
      this.pendingUser = null;
      this.user = user;
    },
  },
};
</script>

<style scoped>
.ud__main { max-width: 48rem; margin: 0 auto; padding: var(--page-heading-gap) 2rem 4rem; }

.ud__head { display: flex; align-items: center; gap: 0.7rem; flex-wrap: wrap; margin-top: 0.4rem; }
.ud__title { font-weight: 700; font-size: 2.1rem; }
.ud__meta { margin-top: 1.6rem; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 12rem), 1fr)); gap: 1rem; }
.ud__meta dt { font-size: 0.74rem; opacity: 0.55; }
.ud__meta dd { font-size: 0.92rem; margin-top: 0.25rem; overflow-wrap: anywhere; }
.ud__status-note { margin-top: 1.5rem; padding: 0.9rem 0; border-top: 1px solid var(--border); border-bottom: 1px solid var(--border); }
.ud__status-note p { margin-top: 0.35rem; font-size: 0.9rem; }
.ud__actions { display: flex; gap: 0.8rem; flex-wrap: wrap; margin-top: 2rem; }
.ud__title, .ud__status-note p { overflow-wrap: anywhere; }
@media (max-width: 40rem) { .ud__main { padding: var(--page-heading-gap) 1rem 3rem; } }
</style>
