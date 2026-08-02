<template>
  <AuthShell compact center-panel :hero="hero" :panel-aria="$t('auth.reset.aria')">
    <div class="auth-card auth-card--register">
      <h2 class="auth-card__title">{{ $t("auth.reset.title") }}</h2>
      <p class="auth-card__hint">
        {{ step === "request" ? $t("auth.reset.subtitle") : $t("auth.reset.codeSubtitle", { email: form.email }) }}
      </p>

      <form v-if="step === 'request'" class="auth-card__form" novalidate @submit.prevent="onRequest">
        <div class="auth-field">
          <label for="reset-email">
            {{ $t("auth.reset.emailLabel") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': errors.email }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M3.5 6h17v12h-17z" />
              <path d="M3.5 7l8.5 6 8.5-6" />
            </svg>
            <input id="reset-email" v-model="form.email" type="email" @input="errors.email = ''" />
          </span>
          <p v-if="errors.email" class="auth-field__msg">{{ errors.email }}</p>
        </div>

        <p v-if="error" class="auth-card__error">{{ error }}</p>

        <button class="auth-card__submit auth-reset__submit" type="submit" :disabled="submitting">
          {{ $t("auth.reset.submit") }}
        </button>
      </form>

      <form v-else class="auth-card__form" novalidate @submit.prevent="onReset">
        <div class="auth-field">
          <label for="reset-code">
            {{ $t("auth.reset.codeLabel") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': resetErrors.code }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 3l7 3v5c0 4.4-2.9 7.4-7 9-4.1-1.6-7-4.6-7-9V6l7-3Z" />
              <path d="M9 11.6l2.1 2.1 4-4.2" />
            </svg>
            <input
              id="reset-code"
              v-model="resetForm.code"
              inputmode="numeric"
              maxlength="6"
              autocomplete="one-time-code"
              @input="resetErrors.code = ''"
            />
          </span>
          <p v-if="resetErrors.code" class="auth-field__msg">{{ resetErrors.code }}</p>
        </div>

        <div class="auth-field">
          <label for="reset-password">
            {{ $t("auth.reset.newPassword") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': resetErrors.password }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 10V8a5 5 0 0 1 10 0v2" />
              <path d="M6 10h12v10H6z" />
            </svg>
            <input
              id="reset-password"
              v-model="resetForm.password"
              :type="showPassword ? 'text' : 'password'"
              :placeholder="$t('auth.reset.passwordPlaceholder')"
              @input="resetErrors.password = ''"
            />
            <button
              type="button"
              class="auth-input__eye"
              :aria-label="showPassword ? $t('auth.login.hidePassword') : $t('auth.login.showPassword')"
              @click="showPassword = !showPassword"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6Z" />
                <path d="M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z" />
                <path v-if="showPassword" d="M4.5 3.5l15 17" />
              </svg>
            </button>
          </span>
          <p v-if="resetErrors.password" class="auth-field__msg">{{ resetErrors.password }}</p>
        </div>

        <div class="auth-field">
          <label for="reset-confirm">
            {{ $t("auth.reset.confirmPassword") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': resetErrors.confirm }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 10V8a5 5 0 0 1 10 0v2" />
              <path d="M6 10h12v10H6z" />
            </svg>
            <input
              id="reset-confirm"
              v-model="resetForm.confirm"
              :type="showConfirm ? 'text' : 'password'"
              @input="resetErrors.confirm = ''"
            />
            <button
              type="button"
              class="auth-input__eye"
              :aria-label="showConfirm ? $t('auth.login.hidePassword') : $t('auth.login.showPassword')"
              @click="showConfirm = !showConfirm"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6Z" />
                <path d="M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z" />
                <path v-if="showConfirm" d="M4.5 3.5l15 17" />
              </svg>
            </button>
          </span>
          <p v-if="resetErrors.confirm" class="auth-field__msg">{{ resetErrors.confirm }}</p>
        </div>

        <p v-if="error" class="auth-card__error">{{ error }}</p>

        <button class="auth-card__submit" type="submit" :disabled="submitting">
          {{ $t("auth.reset.resetSubmit") }}
        </button>
      </form>

      <div class="auth-card__footer">
        <router-link class="text-link" :to="$loc({ name: $routes.auth.login })">
          {{ $t("auth.reset.back") }}
        </router-link>
      </div>
    </div>
  </AuthShell>
</template>

<script>
import { required, email, minLen, validateModel } from "@shared/components/ui/form/validators.js";
import { requestPasswordReset, resetPassword } from "@shared/data/account.js";
import AuthShell from "../../components/auth-shell/AuthShell.vue";

export default {
  name: "AuthReset",
  components: { AuthShell },
  data() {
    return {
      step: "request",
      flowCode: "",
      form: { email: "" },
      resetForm: { code: "", password: "", confirm: "" },
      rules: { email: [required(), email()] },
      resetRules: {
        code: [required()],
        password: [required(), minLen(8, this.$t("auth.reset.passwordMin"))],
        confirm: [required()],
      },
      errors: { email: "" },
      resetErrors: { code: "", password: "", confirm: "" },
      showPassword: false,
      showConfirm: false,
      submitting: false,
      error: "",
    };
  },
  computed: {
    hero() {
      return {
        title: this.$t("auth.reset.welcome.title"),
        subtitle: this.$t("auth.reset.welcome.subtitle"),
        features: [
          {
            icon: "mail",
            title: this.$t("auth.reset.welcome.email.title"),
            text: this.$t("auth.reset.welcome.email.text"),
          },
          {
            icon: "shield",
            title: this.$t("auth.reset.welcome.code.title"),
            text: this.$t("auth.reset.welcome.code.text"),
          },
          {
            icon: "key",
            title: this.$t("auth.reset.welcome.password.title"),
            text: this.$t("auth.reset.welcome.password.text"),
          },
          {
            icon: "clipboard",
            title: this.$t("auth.reset.welcome.tip.title"),
            text: this.$t("auth.reset.welcome.tip.text"),
          },
        ],
      };
    },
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
      const found = validateModel(this.rules, this.form);
      this.errors = { email: "", ...found };
      if (Object.keys(found).length) return;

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
      const found = validateModel(this.resetRules, this.resetForm);
      this.resetErrors = { code: "", password: "", confirm: "", ...found };
      if (Object.keys(found).length) return;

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
/* 第一步只有一个输入框，按钮保持通栏但压低高度，避免头重脚轻；第二步表单与注册页同构，用默认尺寸 */
.auth-reset__submit {
  height: clamp(2.7rem, 4.6vh, 3rem);
  margin-top: clamp(0.2rem, 1.6vh, 0.9rem);
  font-size: clamp(0.95rem, 1.15vw, 1.15rem);
}
/* 本页卡片较矮，步骤列表整体下移，与右侧卡片重心对齐 */
.auth-page >>> .auth-hero__features {
  margin-top: clamp(1.8rem, 8vh, 4.5rem);
}
</style>
