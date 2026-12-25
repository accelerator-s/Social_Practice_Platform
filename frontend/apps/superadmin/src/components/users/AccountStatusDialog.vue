<template>
  <BaseDialog :open="!!user" :title="$t(disabling ? 'superadmin.users.disableTitle' : 'superadmin.users.enableTitle')" size="sm" @close="close">
    <template v-if="user">
      <p class="status-dialog__hint">{{ $t(disabling ? 'superadmin.users.disableHint' : 'superadmin.users.enableHint', { name: user.name || "#" + user.id }) }}</p>
      <p class="status-dialog__account">{{ user.email }}</p>
      <textarea
        v-if="disabling" v-model="reason" class="status-dialog__reason" rows="4" maxlength="200"
        :aria-label="$t('superadmin.users.statusReason')" :placeholder="$t('superadmin.users.reasonRequired')"
        :disabled="saving" @input="error = ''"
      ></textarea>
      <p v-if="error" class="status-dialog__error" role="alert">{{ error }}</p>
    </template>
    <template #footer>
      <BaseButton variant="outline" :disabled="saving" @click="close">{{ $t("superadmin.users.cancel") }}</BaseButton>
      <BaseButton :tone="disabling ? 'danger' : 'default'" :loading="saving" @click="save">
        {{ $t(disabling ? "superadmin.users.confirmDisable" : "superadmin.users.enable") }}
      </BaseButton>
    </template>
  </BaseDialog>
</template>

<script>
import { updateUserStatus } from "@shared/data/superadmin.js";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";

export default {
  name: "AccountStatusDialog",
  components: { BaseButton, BaseDialog },
  props: { user: Object },
  data() { return { reason: "", saving: false, error: "" }; },
  computed: {
    disabling() { return this.user && this.user.status === "active"; },
  },
  watch: {
    user() { this.reason = ""; this.error = ""; },
  },
  methods: {
    close() {
      if (!this.saving) this.$emit("close");
    },
    async save() {
      if (!this.user || this.saving) return;
      const reason = this.reason.trim();
      if (this.disabling && reason.length < 5) {
        this.error = this.$t("superadmin.users.reasonRequired");
        return;
      }
      const id = this.user.id;
      this.saving = true;
      try {
        const updated = await updateUserStatus(id, this.disabling ? "disabled" : "active", reason);
        if (this.user && this.user.id === id) this.$emit("saved", updated);
      } catch (error) {
        this.error = this.$t("superadmin.common.actionFailed");
      } finally {
        this.saving = false;
      }
    },
  },
};
</script>

<style scoped>
.status-dialog__hint { line-height: 1.6; overflow-wrap: anywhere; }
.status-dialog__account { margin-top: 0.3rem; color: var(--ink-secondary); font-size: 0.85rem; overflow-wrap: anywhere; }
.status-dialog__reason {
  display: block;
  width: 100%;
  padding: 0.7rem;
  margin-top: 0.9rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink);
  font: inherit;
  resize: vertical;
}
.status-dialog__reason:focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
.status-dialog__error { margin-top: 0.5rem; font-size: 0.85rem; color: var(--danger); }
</style>
