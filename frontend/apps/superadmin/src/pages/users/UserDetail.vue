<template>
  <div class="ud__main">
    <BaseBackLink class="ud__back" :to="$loc({ name: $routes.superadmin.users.list })">
      {{ $t("superadmin.users.back") }}
    </BaseBackLink>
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
      <p v-if="error" class="ud__error">{{ error }}</p>
      <dl class="ud__meta">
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
      <div v-if="user.role !== 'superadmin'" class="ud__actions">
        <BaseButton variant="outline" @click="toggle">
          {{ user.status === "active" ? $t("superadmin.users.disable") : $t("superadmin.users.enable") }}
        </BaseButton>
      </div>
    </template>

    <BaseDialog :open="showDisable" :title="$t('superadmin.users.disableTitle')" size="sm" @close="showDisable = false">
      <textarea v-model.trim="reason" class="ud__reason" rows="4" maxlength="200"></textarea>
      <p v-if="dialogError" class="ud__error">{{ dialogError }}</p>
      <template #footer>
        <BaseButton variant="outline" @click="showDisable = false">{{ $t("superadmin.users.cancel") }}</BaseButton>
        <BaseButton :disabled="saving" @click="confirmDisable">{{ $t("superadmin.users.confirmDisable") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchUser, updateUserStatus } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const ROLE_KEYS = { superadmin: "roleSuperadmin", admin: "roleAdmin", student: "roleStudent" };

export default {
  name: "UserDetail",
  components: { HeadingSeparator, BaseBackLink, BaseTag, BaseButton, BaseDialog, BaseEmpty, BaseLoading },
  data() { return { user: null, loading: true, saving: false, showDisable: false, reason: "", error: "", dialogError: "" }; },
  created() { this.load(); },
  methods: {
    async load() {
      this.loading = true;
      try { this.user = await fetchUser(this.$route.params.userId); }
      catch (error) { this.error = this.$t("superadmin.common.loadFailed"); }
      finally { this.loading = false; }
    },
    roleLabel(role) {
      const key = ROLE_KEYS[role];
      return key ? this.$t(`superadmin.users.${key}`) : role;
    },
    async toggle() {
      if (this.user.status === "active") { this.showDisable = true; return; }
      await this.setStatus("active", "");
    },
    confirmDisable() {
      if (!this.reason || this.reason.length < 5) {
        this.dialogError = this.$t("superadmin.users.reasonRequired");
        return;
      }
      this.setStatus("disabled", this.reason);
    },
    async setStatus(status, reason) {
      this.saving = true;
      this.error = "";
      this.dialogError = "";
      try {
        this.user = await updateUserStatus(this.user.id, status, reason);
        this.showDisable = false;
        this.reason = "";
      } catch (error) {
        if (this.showDisable) this.dialogError = this.$t("superadmin.common.actionFailed");
        else this.error = this.$t("superadmin.common.actionFailed");
      } finally { this.saving = false; }
    },
  },
};
</script>

<style scoped>
.ud__main { max-width: 48rem; margin: 0 auto; padding: 2rem 2rem 4rem; }
.ud__back { margin-bottom: 1.4rem; }
.ud__head { display: flex; align-items: center; gap: 0.7rem; flex-wrap: wrap; margin-top: 0.4rem; }
.ud__title { font-weight: 700; font-size: 2.1rem; }
.ud__meta { margin-top: 1.6rem; display: grid; grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr)); gap: 1rem; }
.ud__meta dt { font-size: 0.74rem; opacity: 0.55; }
.ud__meta dd { font-size: 0.92rem; margin-top: 0.25rem; overflow-wrap: anywhere; }
.ud__status-note { margin-top: 1.5rem; padding: 0.9rem 0; border-top: 1px solid var(--border); border-bottom: 1px solid var(--border); }
.ud__status-note p { margin-top: 0.35rem; font-size: 0.9rem; }
.ud__actions { margin-top: 2rem; }
.ud__reason { width: 100%; padding: 0.6rem; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); color: var(--ink); resize: vertical; }
.ud__error { color: var(--danger); font-size: 0.84rem; margin-top: 0.6rem; }
</style>
