<template>
  <AuthLayout
    eyebrow="ZHIXING ACROSS THE LAND"
    :title="$t('auth.reset.title')"
    :subtitle="$t('auth.reset.subtitle')"
  >
    <BaseForm ref="form" :model="form" :rules="rules" @submit="onSubmit">
      <BaseFormItem :label="$t('auth.reset.emailLabel')" name="email" required for-id="reset-email">
        <BaseInput
          id="reset-email"
          type="email"
          v-model="form.email"
          :invalid="!!$refs.form && !!$refs.form.errors.email"
        />
      </BaseFormItem>

      <p v-if="sentTo" class="auth-reset__ok">{{ $t("auth.reset.sent", { email: sentTo }) }}</p>
      <p v-if="error" class="auth-reset__err">{{ error }}</p>

      <BaseButton type="submit" block :loading="submitting">{{ $t("auth.reset.submit") }}</BaseButton>
    </BaseForm>

    <template #footer>
      <router-link :to="$loc({ name: $routes.auth.login })">{{ $t("auth.reset.back") }}</router-link>
    </template>
  </AuthLayout>
</template>

<script>
import AuthLayout from "@shared/components/application-shell/AuthLayout.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import { required, email } from "@shared/components/ui/form/validators.js";
import { mockRequestReset } from "@shared/data/account.js";

export default {
  name: "AuthReset",
  components: { AuthLayout, BaseForm, BaseFormItem, BaseInput, BaseButton },
  data() {
    return {
      form: { email: "" },
      rules: { email: [required(), email()] },
      submitting: false,
      sentTo: "",
      error: "",
    };
  },
  methods: {
    async onSubmit() {
      this.submitting = true;
      this.error = "";
      this.sentTo = "";
      try {
        const res = await mockRequestReset(this.form.email);
        this.sentTo = res.sentTo;
      } catch (e) {
        this.error = e.message || this.$t("auth.reset.failed");
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.auth-reset__ok {
  font-size: 0.85rem;
  color: var(--ok);
}
.auth-reset__err {
  font-size: 0.85rem;
  color: var(--danger);
}
</style>
