<template>
  <AuthLayout
    eyebrow="ZHIXING ACROSS THE LAND"
    :title="step === 'form' ? $t('auth.register.titleForm') : $t('auth.register.titleVerify')"
    :subtitle="
      step === 'form'
        ? $t('auth.register.subtitleForm')
        : $t('auth.register.subtitleVerify', { email: form.email })
    "
  >
    <BaseForm
      v-if="step === 'form'"
      ref="form"
      :model="form"
      :rules="rules"
      @submit="onRegister"
    >
      <BaseFormItem :label="$t('auth.register.name')" name="name" required for-id="reg-name">
        <BaseInput id="reg-name" v-model="form.name" :invalid="invalid('name')" />
      </BaseFormItem>
      <BaseFormItem :label="$t('auth.register.email')" name="email" required for-id="reg-email">
        <BaseInput id="reg-email" type="email" v-model="form.email" :invalid="invalid('email')" />
      </BaseFormItem>
      <BaseFormItem :label="$t('auth.register.password')" name="password" required for-id="reg-pass">
        <BaseInput id="reg-pass" type="password" v-model="form.password" :invalid="invalid('password')" />
      </BaseFormItem>
      <BaseFormItem :label="$t('auth.register.confirm')" name="confirm" required for-id="reg-confirm">
        <BaseInput id="reg-confirm" type="password" v-model="form.confirm" :invalid="invalid('confirm')" />
      </BaseFormItem>

      <p v-if="error" class="auth-register__err">{{ error }}</p>
      <BaseButton type="submit" block :loading="submitting">{{ $t("auth.register.submit") }}</BaseButton>
    </BaseForm>

    <form v-else class="auth-register__verify" novalidate @submit.prevent="onVerify">
      <BaseFormItem :label="$t('auth.register.codeLabel')" :error="codeError" for-id="reg-code">
        <BaseInput
          id="reg-code"
          v-model="code"
          :invalid="!!codeError"
          inputmode="numeric"
          pattern="[0-9]{6}"
          maxlength="6"
          autocomplete="one-time-code"
        />
      </BaseFormItem>
      <BaseButton type="submit" block :loading="submitting">{{ $t("auth.register.verifySubmit") }}</BaseButton>
    </form>

    <template #footer>
      <span>{{ $t("auth.register.footerHint") }}</span>
      <router-link class="text-link" :to="$loc({ name: $routes.auth.login })">
        {{ $t("auth.register.footerLink") }}
      </router-link>
    </template>

    <BaseDialog :open="done" :title="$t('auth.register.doneTitle')" @close="goLogin">
      <p>{{ $t("auth.register.doneText") }}</p>
      <template #footer>
        <BaseButton @click="goLogin">{{ $t("auth.register.doneAction") }}</BaseButton>
      </template>
    </BaseDialog>
  </AuthLayout>
</template>

<script>
import AuthLayout from "@shared/components/application-shell/AuthLayout.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import { required, email, minLen } from "@shared/components/ui/form/validators.js";
import { register, verifyEmail } from "@shared/data/account.js";
import { crossAppUrl } from "@shared/navigation/app-links.js";

export default {
  name: "AuthRegister",
  components: { AuthLayout, BaseForm, BaseFormItem, BaseInput, BaseButton, BaseDialog },
  data() {
    return {
      step: "form",
      form: { name: "", email: "", password: "", confirm: "" },
      rules: {
        name: [required()],
        email: [required(), email()],
        password: [required(), minLen(6, this.$t("auth.register.passwordMinLen"))],
        confirm: [required()],
      },
      code: "",
      codeError: "",
      submitting: false,
      error: "",
      done: false,
    };
  },
  methods: {
    invalid(field) {
      return !!this.$refs.form && !!this.$refs.form.errors[field];
    },
    async onRegister() {
      this.submitting = true;
      this.error = "";
      try {
        const result = await register(this.form);
        this.code = result.devVerificationCode || "";
        this.step = "verify";
      } catch (e) {
        this.error = e.message || this.$t("auth.register.failed");
      } finally {
        this.submitting = false;
      }
    },
    async onVerify() {
      this.codeError = "";
      if (!/^[0-9]{6}$/.test(this.code)) {
        this.codeError = this.$t("auth.register.codeError");
        return;
      }
      this.submitting = true;
      try {
        const result = await verifyEmail({ email: this.form.email, code: this.code });
        const target = crossAppUrl("profileSetup", { locale: this.$route.params.locale });
        window.location.replace(`${target}#setup=${encodeURIComponent(result.setupCode)}`);
      } catch (e) {
        this.codeError = e.message || this.$t("auth.register.codeError");
      } finally {
        this.submitting = false;
      }
    },
    goLogin() {
      this.done = false;
      this.$router.push(this.$loc({ name: this.$routes.auth.login }));
    },
  },
};
</script>

<style scoped>
.auth-register__err {
  font-size: 0.85rem;
  color: var(--danger);
}
.auth-register__verify {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}
</style>
