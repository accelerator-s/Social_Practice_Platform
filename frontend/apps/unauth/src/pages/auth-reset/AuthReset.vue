<template>
  <AuthLayout
    eyebrow="ZHIXING ACROSS THE LAND"
    :title="$t('auth.reset.title')"
    :subtitle="$t(step === 'request' ? 'auth.reset.subtitle' : 'auth.reset.codeSubtitle', { email: form.email })"
  >
    <BaseForm v-if="step === 'request'" ref="form" :model="form" :rules="rules" @submit="onRequest">
      <BaseFormItem :label="$t('auth.reset.emailLabel')" name="email" required for-id="reset-email">
        <BaseInput
          id="reset-email"
          type="email"
          v-model="form.email"
          :invalid="!!$refs.form && !!$refs.form.errors.email"
        />
      </BaseFormItem>

      <p v-if="error" class="auth-reset__err">{{ error }}</p>

      <BaseButton type="submit" block :loading="submitting">{{ $t("auth.reset.submit") }}</BaseButton>
    </BaseForm>

    <BaseForm v-else ref="resetForm" :model="resetForm" :rules="resetRules" @submit="onReset">
      <BaseFormItem :label="$t('auth.reset.codeLabel')" name="code" required for-id="reset-code">
        <BaseInput id="reset-code" v-model="resetForm.code" inputmode="numeric" maxlength="6" autocomplete="one-time-code" />
      </BaseFormItem>
      <BaseFormItem :label="$t('auth.reset.newPassword')" name="password" required for-id="reset-password">
        <BaseInput id="reset-password" v-model="resetForm.password" type="password" :placeholder="$t('auth.reset.passwordPlaceholder')" />
      </BaseFormItem>
      <BaseFormItem :label="$t('auth.reset.confirmPassword')" name="confirm" required for-id="reset-confirm">
        <BaseInput id="reset-confirm" v-model="resetForm.confirm" type="password" />
      </BaseFormItem>
      <p v-if="error" class="auth-reset__err">{{ error }}</p>
      <BaseButton type="submit" block :loading="submitting">{{ $t("auth.reset.resetSubmit") }}</BaseButton>
    </BaseForm>

    <template #footer>
      <router-link class="text-link" :to="$loc({ name: $routes.auth.login })">{{ $t("auth.reset.back") }}</router-link>
    </template>
  </AuthLayout>
</template>

<script>
import AuthLayout from "@shared/components/application-shell/AuthLayout.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import { required, email, minLen } from "@shared/components/ui/form/validators.js";
import { requestPasswordReset, resetPassword } from "@shared/data/account.js";

export default {
  name: "AuthReset",
  components: { AuthLayout, BaseForm, BaseFormItem, BaseInput, BaseButton },
  data() {
    return {
      step: "request",
      flowCode: "",
      form: { email: "" },
      resetForm: { code: "", password: "", confirm: "" },
      rules: { email: [required(), email()] },
      submitting: false,
      error: "",
      resetRules: {
        code: [required()],
        password: [required(), minLen(8, this.$t("auth.reset.passwordMin"))],
        confirm: [required()],
      },
    };
  },
  created() {
    const params = new URLSearchParams(window.location.hash.replace(/^#/, ""));
    const flowCode = params.get("code");
    const email = params.get("email");
    if (flowCode && email) {
      this.flowCode = flowCode;
      this.form.email = email;
      this.step = "reset";
    }
  },
  methods: {
    async onRequest() {
      this.submitting = true;
      this.error = "";
      try {
        const res = await requestPasswordReset(this.form.email);
        this.flowCode = res.flowCode;
        const hash = new URLSearchParams({ code: this.flowCode, email: this.form.email });
        history.replaceState(null, "", `${window.location.pathname}${window.location.search}#${hash}`);
        this.step = "reset";
      } catch (e) {
        this.error = e.message || this.$t("auth.reset.failed");
      } finally {
        this.submitting = false;
      }
    },
    async onReset() {
      this.error = "";
      if (!/^\d{6}$/.test(this.resetForm.code)) {
        this.error = this.$t("auth.reset.codeError");
        return;
      }
      if (this.resetForm.password !== this.resetForm.confirm) {
        this.error = this.$t("auth.reset.passwordMismatch");
        return;
      }
      this.submitting = true;
      try {
        await resetPassword({
          flowCode: this.flowCode,
          email: this.form.email,
          code: this.resetForm.code,
          password: this.resetForm.password,
          confirm: this.resetForm.confirm,
        });
        history.replaceState(null, "", window.location.pathname + window.location.search);
        this.$router.push(this.$loc({ name: this.$routes.auth.login }));
      } catch (e) {
        this.error = e.message || this.$t("auth.reset.resetFailed");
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
