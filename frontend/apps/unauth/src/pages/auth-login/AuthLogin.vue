<template>
  <LoginScene :hero="hero" :panel-aria="$t('auth.login.aria')">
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
              autocomplete="username"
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
              autocomplete="current-password"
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

        <p v-if="error" id="login-error" class="auth-card__error" role="alert">{{ error }}</p>

        <button class="auth-card__submit" type="submit" :disabled="submitting" :aria-busy="submitting">
          <span>{{ submitting ? $t("auth.login.submitting") : $t("auth.login.submit") }}</span>
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 12h17m-7-7 7 7-7 7" /></svg>
        </button>
      </form>
    </div>

  </LoginScene>
</template>

<script>
import { login, needsProfileCompletion } from "@shared/data/account.js";
import { goToAppRoute, resumeAppRoute } from "@shared/navigation/app-links.js";
import { authWelcome } from "../../components/auth-shell/auth-welcome.js";
import LoginScene from "../../components/auth-shell/LoginScene.vue";

export default {
  name: "AuthLogin",
  components: { LoginScene },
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
      return authWelcome((key) => this.$t(key));
    },
  },
  methods: {
    async onLogin() {
      if (this.submitting) return;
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
