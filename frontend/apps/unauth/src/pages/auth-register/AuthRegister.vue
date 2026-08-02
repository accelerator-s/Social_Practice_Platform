<template>
  <AuthShell compact :hero="hero" :panel-aria="$t('auth.register.aria')">
    <div class="auth-card auth-card--register auth-card--signup">
      <h2 class="auth-card__title">
        {{ step === "form" ? $t("auth.register.titleForm") : $t("auth.register.titleVerify") }}
      </h2>
      <p v-if="step === 'verify'" class="auth-card__hint">
        {{ $t("auth.register.subtitleVerify", { email: form.email }) }}
      </p>

      <form v-if="step === 'form'" class="auth-card__form" novalidate @submit.prevent="onRegister">
        <div class="auth-field">
          <label for="reg-email">
            {{ $t("auth.register.email") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': errors.email }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M3.5 6h17v12h-17z" />
              <path d="M3.5 7l8.5 6 8.5-6" />
            </svg>
            <input
              id="reg-email"
              v-model="form.email"
              type="email"
              :placeholder="$t('auth.register.emailPlaceholder')"
              @input="errors.email = ''"
            />
          </span>
          <p v-if="errors.email" class="auth-field__msg">{{ errors.email }}</p>
        </div>

        <div class="auth-field">
          <label for="reg-password">
            {{ $t("auth.register.password") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': errors.password }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 10V8a5 5 0 0 1 10 0v2" />
              <path d="M6 10h12v10H6z" />
            </svg>
            <input
              id="reg-password"
              v-model="form.password"
              :type="showPassword ? 'text' : 'password'"
              :placeholder="$t('auth.register.passwordPlaceholder')"
              @input="errors.password = ''"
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
          <p v-if="errors.password" class="auth-field__msg">{{ errors.password }}</p>
        </div>

        <div class="auth-field">
          <label for="reg-confirm">
            {{ $t("auth.register.confirm") }}<span class="auth-field__req">*</span>
          </label>
          <span class="auth-input" :class="{ 'auth-input--invalid': errors.confirm }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 10V8a5 5 0 0 1 10 0v2" />
              <path d="M6 10h12v10H6z" />
            </svg>
            <input
              id="reg-confirm"
              v-model="form.confirm"
              :type="showConfirm ? 'text' : 'password'"
              :placeholder="$t('auth.register.confirmPlaceholder')"
              @input="errors.confirm = ''"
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
          <p v-if="errors.confirm" class="auth-field__msg">{{ errors.confirm }}</p>
        </div>

        <p v-if="error" class="auth-card__error">{{ error }}</p>

        <button class="auth-card__submit" type="submit" :disabled="submitting">
          {{ $t("auth.register.submit") }}
        </button>
      </form>

      <form v-else class="auth-card__form" novalidate @submit.prevent="onVerify">
        <div class="auth-field">
          <label for="reg-code">{{ $t("auth.register.codeLabel") }}</label>
          <span class="auth-input" :class="{ 'auth-input--invalid': codeError }">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 3l7 3v5c0 4.4-2.9 7.4-7 9-4.1-1.6-7-4.6-7-9V6l7-3Z" />
              <path d="M9 11.6l2.1 2.1 4-4.2" />
            </svg>
            <input
              id="reg-code"
              v-model="code"
              inputmode="numeric"
              pattern="[0-9]{6}"
              maxlength="6"
              autocomplete="one-time-code"
              @input="codeError = ''"
            />
          </span>
          <p v-if="codeError" class="auth-field__msg">{{ codeError }}</p>
        </div>

        <button class="auth-card__submit" type="submit" :disabled="submitting">
          {{ $t("auth.register.verifySubmit") }}
        </button>
      </form>

      <div class="auth-card__footer">
        <span>{{ $t("auth.register.footerHint") }}</span>
        <router-link class="text-link" :to="$loc({ name: $routes.auth.login })">
          {{ $t("auth.register.footerLink") }}
        </router-link>
      </div>
    </div>
  </AuthShell>
</template>

<script>
import { required, email, minLen, validateModel } from "@shared/components/ui/form/validators.js";
import { register, verifyEmail } from "@shared/data/account.js";
import { crossAppUrl } from "@shared/navigation/app-links.js";
import AuthShell from "../../components/auth-shell/AuthShell.vue";

export default {
  name: "AuthRegister",
  components: { AuthShell },
  data() {
    return {
      step: "form",
      form: { email: "", password: "", confirm: "" },
      rules: {
        email: [required(), email()],
        password: [required(), minLen(8, this.$t("auth.register.passwordMinLen"))],
        confirm: [required()],
      },
      errors: { email: "", password: "", confirm: "" },
      showPassword: false,
      showConfirm: false,
      code: "",
      codeError: "",
      submitting: false,
      error: "",
    };
  },
  computed: {
    hero() {
      return {
        title: this.$t("auth.register.welcome.title"),
        subtitle: this.$t("auth.register.welcome.subtitle"),
        features: [
          {
            icon: "map",
            title: this.$t("auth.register.welcome.explore.title"),
            text: this.$t("auth.register.welcome.explore.text"),
          },
          {
            icon: "clipboard",
            title: this.$t("auth.register.welcome.record.title"),
            text: this.$t("auth.register.welcome.record.text"),
          },
          {
            icon: "partners",
            title: this.$t("auth.register.welcome.connect.title"),
            text: this.$t("auth.register.welcome.connect.text"),
          },
          {
            icon: "mail",
            title: this.$t("auth.register.welcome.verify.title"),
            text: this.$t("auth.register.welcome.verify.text"),
          },
        ],
        tags: ["map", "apply", "outcome", "team"].map((key) =>
          this.$t(`auth.register.welcome.tags.${key}`)
        ),
      };
    },
  },
  methods: {
    async onRegister() {
      const found = validateModel(this.rules, this.form);
      this.errors = { email: "", password: "", confirm: "", ...found };
      if (Object.keys(found).length) return;

      this.submitting = true;
      this.error = "";
      try {
        await register(this.form);
        this.code = "";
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
  },
};
</script>
