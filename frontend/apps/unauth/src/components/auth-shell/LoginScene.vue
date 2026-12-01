<template>
  <div class="login-scene" :class="{ 'login-scene--en': $route.params.locale === 'en', 'login-scene--flow': flow, 'login-scene--shared-welcome': sharedWelcome }" :style="backgrounds">
    <header class="login-scene__header">
      <div class="login-scene__brand">
        <img :src="`${base}logo.svg`" alt="" />
        <span>{{ $t('common.brand') }}</span>
      </div>
      <div class="login-scene__actions">
        <LanguageToggle />
        <button type="button" class="login-scene__theme" :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')" @click="toggleTheme">
          <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="30" />
        </button>
      </div>
    </header>

    <main class="login-scene__main">
      <div class="login-scene__welcome">
        <p class="login-scene__eyebrow">{{ $t('auth.login.eyebrow') }}</p>
        <AuthHero :title="hero.title" :subtitle="hero.subtitle" :features="hero.features" :tags="hero.tags" />
      </div>
      <section class="login-scene__panel" :aria-label="panelAria"><slot /></section>
    </main>

    <footer class="login-scene__footer">
      <p class="login-scene__quote">{{ $t('auth.login.quote') }}</p>
      <p class="login-scene__copyright">© {{ year }}&nbsp; {{ $t('auth.login.copyright') }}</p>
      <div class="login-scene__signature" aria-hidden="true">
        <span>{{ $t('auth.login.signature') }}</span>
        <svg viewBox="0 0 315 60" fill="none"><path d="M2 58C47 25 94 39 207 12M142 45L314 7M142 45L204 20" /></svg>
      </div>
    </footer>
  </div>
</template>

<script>
import AuthHero from './AuthHero.vue';
import BaseIcon from '@shared/components/ui/BaseIcon.vue';
import LanguageToggle from '@shared/components/ui/LanguageToggle.vue';
import { getTheme, toggleTheme, onThemeChange } from '@shared/theme.js';

export default {
  name: 'LoginScene',
  components: { AuthHero, BaseIcon, LanguageToggle },
  props: { sharedWelcome: { type: Boolean, default: false }, flow: { type: Boolean, default: false }, hero: { type: Object, required: true }, panelAria: { type: String, required: true } },
  data: () => ({ base: import.meta.env.BASE_URL, isDark: getTheme() === 'dark', year: new Date().getFullYear() }),
  computed: {
    backgrounds() {
      return {
        '--scene-dark': `url(${this.base}img/login-landscape-dark.png)`,
        '--scene-light': `url(${this.base}img/login-landscape-light.png)`,
      };
    },
  },
  mounted() { this.offTheme = onThemeChange(theme => { this.isDark = theme === 'dark'; }); },
  beforeDestroy() { if (this.offTheme) this.offTheme(); },
  methods: { toggleTheme },
};
</script>

<style src="./auth-card.css"></style>
<style src="./login-scene.css"></style>
