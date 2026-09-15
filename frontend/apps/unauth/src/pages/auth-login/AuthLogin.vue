<template>
  <AuthShell :hero="hero" :panel-aria="$t('auth.login.aria')">
    <div class="auth-card auth-card--login">
      <h2 class="auth-card__title">{{ $t("auth.login.title") }}</h2>
      <p class="auth-card__hint">
        {{ $t("auth.login.registerPrompt") }}
        <router-link class="text-link" :to="$loc({ name: $routes.auth.register })">
          {{ $t("auth.login.registerLink") }}
        </router-link>
      </p>

      <form class="auth-card__form" novalidate @submit.prevent="onLogin">
        <div class="auth-field">
          <label for="login-account">{{ $t("auth.login.accountLabel") }}</label>
          <span class="auth-input">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z" />
              <path d="M4.5 21a7.5 7.5 0 0 1 15 0" />
            </svg>
            <input
              id="login-account"
              v-model="form.account"
              type="text"
              :placeholder="$t('auth.login.accountPlaceholder')"
            />
          </span>
        </div>

        <div class="auth-field">
          <span class="auth-field__head">
            <label for="login-password">{{ $t("auth.login.passwordLabel") }}</label>
            <router-link class="text-link" :to="$loc({ name: $routes.auth.reset })">
              {{ $t("auth.login.forgot") }}
            </router-link>
          </span>
          <span class="auth-input">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 10V8a5 5 0 0 1 10 0v2" />
              <path d="M6 10h12v10H6z" />
            </svg>
            <input
              id="login-password"
              v-model="form.password"
              :type="showPassword ? 'text' : 'password'"
              :placeholder="$t('auth.login.passwordPlaceholder')"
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
        </div>

        <p v-if="error" class="auth-card__error">{{ error }}</p>

        <button class="auth-card__submit" type="submit" :disabled="submitting">
          {{ submitting ? $t("auth.login.submitting") : $t("auth.login.submit") }}
        </button>
      </form>
    </div>

    <template #quote>
      <p class="login-quote">
        <span class="login-quote__line"></span>
        <span class="login-quote__text">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 3l7 3v5c0 4.4-2.9 7.4-7 9-4.1-1.6-7-4.6-7-9V6l7-3Z" />
            <path d="M9 11.6l2.1 2.1 4-4.2" />
          </svg>
          {{ $t("auth.login.quote") }}
        </span>
        <span class="login-quote__line"></span>
      </p>
    </template>
  </AuthShell>
</template>

<script>
import { login, needsProfileCompletion } from "@shared/data/account.js";
import { goToAppRoute, resumeAppRoute } from "@shared/navigation/app-links.js";
import AuthShell from "../../components/auth-shell/AuthShell.vue";

export default {
  name: "AuthLogin",
  components: { AuthShell },
  data() {
    return {
      form: { account: "", password: "" },
      showPassword: false,
      submitting: false,
      error: "",
    };
  },
  computed: {
    hero() {
      return {
        title: this.$t("auth.login.welcome.title"),
        subtitle: this.$t("auth.login.welcome.subtitle"),
        features: [
          {
            icon: "map",
            title: this.$t("auth.login.welcome.explore.title"),
            text: this.$t("auth.login.welcome.explore.text"),
          },
          {
            icon: "clipboard",
            title: this.$t("auth.login.welcome.record.title"),
            text: this.$t("auth.login.welcome.record.text"),
          },
          {
            icon: "partners",
            title: this.$t("auth.login.welcome.connect.title"),
            text: this.$t("auth.login.welcome.connect.text"),
          },
          {
            icon: "shield",
            title: this.$t("auth.login.welcome.responsibility.title"),
            text: this.$t("auth.login.welcome.responsibility.text"),
          },
        ],
        tags: ["rural", "eco", "culture", "community", "industry"].map((key) =>
          this.$t(`auth.login.welcome.tags.${key}`)
        ),
      };
    },
  },
  methods: {
    async onLogin() {
      this.submitting = true;
      this.error = "";
      try {
        const result = await login(this.form);
        if (needsProfileCompletion(result.user)) {
          goToAppRoute("profileSetup", { locale: this.$route.params.locale, returnTo: this.$route.query.returnTo });
        } else {
          resumeAppRoute(this.$route.query.returnTo, this.$route.params.locale);
        }
      } catch (e) {
        this.error = e.message || this.$t("auth.login.failed");
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.login-quote {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 0.85rem;
  width: 100%;
  color: var(--ink-secondary);
  font-size: clamp(0.85rem, 1.24vw, 1.2rem);
  white-space: nowrap;
}
.login-quote__text {
  display: inline-flex;
  align-items: center;
  gap: 0.45rem;
}
.login-quote__text svg {
  width: 1.1rem;
  height: 1.1rem;
  flex: none;
}
.login-quote__text svg path {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.login-quote__line {
  height: 1px;
  background: var(--border);
}
@media (max-width: 48rem) {
  .login-quote {
    font-size: 0.78rem;
    white-space: normal;
    text-align: center;
  }
}
</style>
