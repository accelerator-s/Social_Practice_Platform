<template>
  <button
    class="lang-toggle"
    type="button"
    :aria-label="$t('common.language.toggle')"
    :title="$t('common.language.toggle')"
    @click="switchLocale"
  >
    <BaseIcon name="globe" :size="20" />
    <span class="lang-toggle__code">{{ targetLabel }}</span>
  </button>
</template>

<script>
import BaseIcon from "./BaseIcon.vue";
import { resolveLocale } from "@shared/router/locale-path.js";
import { nextLocale, rememberLocale } from "@shared/i18n/locale.js";

export default {
  name: "LanguageToggle",
  components: { BaseIcon },
  computed: {
    current() {
      return resolveLocale(this.$route.params.locale);
    },
    target() {
      return nextLocale(this.current);
    },
    // 显示将要切到的语言，让用户明确点击后果。
    targetLabel() {
      return this.$t(`common.language.${this.target}`);
    },
  },
  methods: {
    switchLocale() {
      const target = this.target;
      rememberLocale(target);
      this.$router.push({
        name: this.$route.name,
        params: { ...this.$route.params, locale: target },
        query: this.$route.query,
      });
    },
  },
};
</script>

<style scoped>
.lang-toggle {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
  padding: 0 0.4rem;
  height: 2.4rem;
  border: none;
  background: transparent;
  color: inherit;
  cursor: pointer;
  font: inherit;
  line-height: 1;
  opacity: 0.85;
  transition: opacity 0.2s ease, transform 0.18s ease;
}
.lang-toggle:hover {
  opacity: 1;
  transform: translateY(-1px);
}
.lang-toggle:active {
  transform: translateY(1px);
}
.lang-toggle >>> svg {
  transition: transform 0.22s ease;
}
.lang-toggle:hover >>> svg {
  transform: rotate(12deg);
}
.lang-toggle__code {
  font-size: 0.8rem;
  font-weight: 600;
  letter-spacing: 0.02em;
}
</style>
