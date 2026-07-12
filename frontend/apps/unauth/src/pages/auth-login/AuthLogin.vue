<template>
  <div class="login-page">
    <main class="login-page__main">
      <section class="login-card" :aria-label="$t('auth.login.aria')">
        <div class="login-card__intro">
          <div>
            <h1 class="login-card__title">{{ $t("auth.login.title") }}</h1>
            <p class="login-card__subtitle">{{ $t("auth.login.subtitle") }}</p>
          </div>

          <div class="ink-landscape" aria-hidden="true"></div>
        </div>

        <form class="login-card__form" novalidate @submit.prevent="onLogin">
          <label class="login-field" for="login-account">
            <span>{{ $t("auth.login.accountLabel") }}</span>
            <span class="login-input">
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
          </label>

          <label class="login-field" for="login-password">
            <span>{{ $t("auth.login.passwordLabel") }}</span>
            <span class="login-input">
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
                class="login-input__eye"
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
          </label>

          <div class="login-card__tools">
            <label class="login-card__remember">
              <input type="checkbox" />
              <span>{{ $t("auth.login.remember") }}</span>
            </label>
            <router-link class="text-link" :to="$loc({ name: $routes.auth.reset })">{{ $t("auth.login.forgot") }}</router-link>
          </div>

          <p v-if="error" class="login-card__error">{{ error }}</p>

          <button class="login-card__submit" type="submit" :disabled="submitting">
            {{ submitting ? $t("auth.login.submitting") : $t("auth.login.submit") }}
          </button>
          <button class="login-card__register" type="button" @click="goRegister">{{ $t("auth.login.register") }}</button>

          <p class="login-card__quote">
            <span></span>
            {{ $t("auth.login.quote") }}
            <span></span>
          </p>
        </form>
      </section>
    </main>
  </div>
</template>

<script>
import { mockLogin } from "@shared/data/account.js";
import { goToAppRoute } from "@shared/navigation/app-links.js";

export default {
  name: "AuthLogin",
  data() {
    return {
      form: { account: "", password: "" },
      showPassword: false,
      submitting: false,
      error: "",
    };
  },
  methods: {
    async onLogin() {
      this.submitting = true;
      this.error = "";
      try {
        await mockLogin(this.form);
        goToAppRoute("portalHome", { locale: this.$route.params.locale });
      } catch (e) {
        this.error = e.message || this.$t("auth.login.failed");
      } finally {
        this.submitting = false;
      }
    },
    goRegister() {
      this.$router.push(this.$loc({ name: this.$routes.auth.register }));
    },
  },
};
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100%;
}
.login-page::before {
  content: "";
  position: fixed;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(color-mix(in srgb, var(--pencil) 7%, transparent) 1px, transparent 1px),
    linear-gradient(90deg, color-mix(in srgb, var(--pencil) 7%, transparent) 1px, transparent 1px),
    radial-gradient(circle at 18% 32%, color-mix(in srgb, var(--pencil) 11%, transparent) 0 2px, transparent 3px),
    radial-gradient(circle at 72% 22%, color-mix(in srgb, var(--pencil) 10%, transparent) 0 2px, transparent 3px);
  background-size: 38px 38px, 38px 38px, 120px 120px, 150px 150px;
  opacity: 0.6;
}
.login-page__main {
  position: relative;
  z-index: 1;
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 4.5rem 2rem;
}
.login-card {
  display: grid;
  grid-template-columns: minmax(18rem, 0.9fr) minmax(22rem, 1fr);
  width: min(100%, 58rem);
  min-height: 25rem;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--border) 88%, transparent);
  border-radius: 8px;
  background: color-mix(in srgb, var(--surface) 88%, transparent);
  box-shadow: 0 1.6rem 3.8rem color-mix(in srgb, var(--shadow) 82%, transparent);
  backdrop-filter: blur(24px) saturate(1.08);
  -webkit-backdrop-filter: blur(24px) saturate(1.08);
}
.login-card__intro {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 25rem;
  padding: 3.4rem 3.25rem 0.8rem;
}
.login-card__intro::after {
  content: "";
  position: absolute;
  top: 2.6rem;
  right: 0;
  width: 1px;
  height: calc(100% - 5.2rem);
  background: color-mix(in srgb, var(--border) 72%, transparent);
}
.login-card__title {
  font-family: "DunHuangFeiTianXingKai", "ShipleyRegular", serif;
  font-size: clamp(3.9rem, 7vw, 5.2rem);
  line-height: 0.95;
  color: color-mix(in srgb, var(--ink) 92%, #003b1c);
  font-weight: normal;
}
.login-card__subtitle {
  margin-top: 1.15rem;
  font-size: 1rem;
  line-height: 1.6;
  color: color-mix(in srgb, var(--ink) 62%, transparent);
}
.ink-landscape {
  position: relative;
  width: calc(100% + 3.25rem);
  min-height: 15.8rem;
  margin-left: -3.25rem;
  margin-right: -0.9rem;
  margin-bottom: -0.8rem;
  overflow: hidden;
  background-image: url("/img/login-landscape.png");
  background-repeat: no-repeat;
  background-position: center 42%;
  background-size: 116% auto;
  opacity: 0.92;
  -webkit-mask-image:
    linear-gradient(90deg, transparent 0, #000 7%, #000 94%, transparent 100%),
    linear-gradient(180deg, transparent 0, #000 9%, #000 86%, transparent 100%);
  -webkit-mask-composite: source-in;
  mask-image:
    linear-gradient(90deg, transparent 0, #000 7%, #000 94%, transparent 100%),
    linear-gradient(180deg, transparent 0, #000 9%, #000 86%, transparent 100%);
  mask-composite: intersect;
}
.ink-landscape::after {
  content: "";
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(90deg, color-mix(in srgb, var(--surface) 88%, transparent), transparent 15%, transparent 86%, color-mix(in srgb, var(--surface) 82%, transparent)),
    linear-gradient(180deg, color-mix(in srgb, var(--surface) 85%, transparent), transparent 18%, transparent 82%, color-mix(in srgb, var(--surface) 88%, transparent));
  mix-blend-mode: lighten;
  opacity: 0.36;
}
.login-card__form {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 1.18rem;
  padding: 3.1rem 3.35rem 2.15rem;
}
.login-field {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  font-size: 0.98rem;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: color-mix(in srgb, var(--ink) 76%, transparent);
}
.login-input {
  display: grid;
  grid-template-columns: 1.7rem 1fr auto;
  align-items: center;
  min-height: 3.2rem;
  padding: 0 0.9rem;
  border: 1px solid color-mix(in srgb, var(--border) 92%, transparent);
  border-radius: 4px;
  background: color-mix(in srgb, var(--surface) 72%, transparent);
  box-shadow: inset 0 0 0 1px color-mix(in srgb, #fff 34%, transparent);
}
.login-input svg {
  width: 1.22rem;
  height: 1.22rem;
  color: color-mix(in srgb, var(--ink) 33%, transparent);
}
.login-input svg path {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.login-input input {
  width: 100%;
  min-width: 0;
  border: 0;
  outline: none;
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 0.96rem;
  font-weight: 400;
}
.login-input input::placeholder {
  color: color-mix(in srgb, var(--ink) 32%, transparent);
}
.login-input:focus-within {
  border-color: color-mix(in srgb, var(--pencil) 50%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 9%, transparent);
}
.login-input__eye {
  display: inline-flex;
  align-items: center;
  margin-left: 0.65rem;
  padding: 0;
  border: 0;
  background: none;
  cursor: pointer;
}
.login-card__tools {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-top: 0.05rem;
  font-size: 0.95rem;
}
.login-card__remember {
  display: inline-flex;
  align-items: center;
  gap: 0.6rem;
  color: color-mix(in srgb, var(--ink) 65%, transparent);
}
.login-card__remember input {
  width: 1rem;
  height: 1rem;
  accent-color: var(--pencil);
}
.login-card__tools a {
  color: color-mix(in srgb, var(--pencil) 82%, var(--ink));
  font-weight: 700;
}
.login-card__error {
  margin: -0.2rem 0;
  font-size: 0.88rem;
  line-height: 1.5;
  color: var(--danger);
}
.login-card__submit,
.login-card__register {
  width: 100%;
  min-height: 3.35rem;
  border-radius: 4px;
  font: inherit;
  font-size: 1.1rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  cursor: pointer;
}
.login-card__submit:disabled {
  cursor: progress;
  opacity: 0.72;
}
.login-card__submit {
  margin-top: 0.35rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 88%, #004c21);
  background: linear-gradient(
    180deg,
    color-mix(in srgb, var(--pencil) 94%, #0b9a3f),
    color-mix(in srgb, var(--pencil) 86%, #003e1f)
  );
  color: var(--on-accent);
  box-shadow: 0 0.5rem 1.1rem color-mix(in srgb, var(--pencil) 20%, transparent);
}
.login-card__register {
  border: 1px solid color-mix(in srgb, var(--pencil) 70%, transparent);
  background: color-mix(in srgb, var(--surface) 50%, transparent);
  color: color-mix(in srgb, var(--pencil) 84%, var(--ink));
}
.login-card__quote {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 0.85rem;
  margin-top: 0.65rem;
  color: color-mix(in srgb, var(--ink) 42%, transparent);
  font-size: 0.88rem;
  white-space: nowrap;
}
.login-card__quote span {
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent,
    color-mix(in srgb, var(--border) 95%, transparent)
  );
}
.login-card__quote span:last-child {
  transform: scaleX(-1);
}
@media (max-width: 48rem) {
  .login-page__main {
    align-items: flex-start;
    padding: 2.5rem 1.1rem;
  }
  .login-card {
    grid-template-columns: 1fr;
    width: min(100%, 26rem);
  }
  .login-card__intro {
    min-height: 15rem;
    padding: 2rem 1.6rem 0;
  }
  .login-card__intro::after {
    display: none;
  }
  .login-card__title {
    font-size: 3.5rem;
  }
  .ink-landscape {
    width: calc(100% + 1.6rem);
    margin-left: -1.6rem;
    margin-top: 0.5rem;
    margin-right: 0;
    min-height: 14.2rem;
    background-size: 112% auto;
  }
  .login-card__form {
    padding: 1.5rem 1.35rem 1.65rem;
  }
  .login-card__quote {
    font-size: 0.78rem;
  }
}
@media (max-width: 25rem) {
  .login-card__tools {
    align-items: flex-start;
    flex-direction: column;
  }
  .login-card__quote {
    white-space: normal;
    text-align: center;
  }
}
</style>
