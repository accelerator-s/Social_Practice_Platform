<!-- 审核控制台顶栏 —— 品牌 + 主导航 + 返回平台首页 + 主题切换。纯 CSS，不含 3D。 -->
<template>
  <header class="rv-header">
    <router-link class="rv-header__brand" :to="$loc({ name: $routes.admin.dashboard })">
      {{ $t("admin.header.brand") }}
    </router-link>
    <nav class="rv-header__nav">
      <router-link
        v-for="link in links"
        :key="link.name"
        class="rv-header__link"
        :to="$loc({ name: link.name })"
      >
        {{ $t(link.key) }}
      </router-link>
    </nav>
    <div class="rv-header__actions">
      <LanguageToggle />
      <a class="rv-header__portal" :href="portalUrl">{{ $t("admin.header.backToPortal") }}</a>
      <button
        class="rv-header__theme"
        type="button"
        :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')"
        @click="onToggle"
      >
        <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="20" />
      </button>
    </div>
  </header>
</template>

<script>
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import LanguageToggle from "@shared/components/ui/LanguageToggle.vue";
import { crossAppUrl } from "@shared/navigation/app-links.js";
import { ROUTE } from "@shared/router/route-names.js";
import { getTheme, toggleTheme, onThemeChange } from "@shared/theme.js";

const LINKS = [
  { name: ROUTE.admin.dashboard, key: "admin.header.nav.dashboard" },
  { name: ROUTE.admin.projects.list, key: "admin.header.nav.projects" },
  { name: ROUTE.admin.outcomes.list, key: "admin.header.nav.outcomes" },
  { name: ROUTE.admin.governance, key: "admin.header.nav.governance" },
  { name: ROUTE.admin.records, key: "admin.header.nav.records" },
];

export default {
  name: "AdminHeader",
  components: { BaseIcon, LanguageToggle },
  data() {
    return { isDark: getTheme() === "dark", links: LINKS };
  },
  computed: {
    portalUrl() {
      return crossAppUrl("portalHome", { locale: this.$route.params.locale });
    },
  },
  mounted() {
    this._off = onThemeChange((t) => {
      this.isDark = t === "dark";
    });
  },
  beforeDestroy() {
    if (this._off) this._off();
  },
  methods: {
    onToggle() {
      toggleTheme();
    },
  },
};
</script>

<style scoped>
.rv-header {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  gap: 1.4rem;
  padding: 1rem 2rem;
  background: color-mix(in srgb, var(--paper) 82%, transparent);
  border-bottom: 1px solid var(--border);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}
.rv-header__brand {
  font-family: "ShipleyRegular", serif;
  font-size: 1.2rem;
  letter-spacing: 0.05em;
  color: var(--ink);
  white-space: nowrap;
}
.rv-header__nav {
  display: flex;
  flex-wrap: wrap;
  gap: 0.3rem 1.1rem;
  margin-right: auto;
}
.rv-header__link {
  font-size: 0.86rem;
  opacity: 0.7;
  color: var(--ink);
  padding: 0.2rem 0;
  border-bottom: 2px solid transparent;
}
.rv-header__link:hover {
  opacity: 1;
  color: var(--pencil);
}
.rv-header__link.router-link-exact-active {
  opacity: 1;
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.rv-header__actions {
  display: flex;
  align-items: center;
  gap: 1rem;
}
.rv-header__portal {
  font-size: 0.82rem;
  opacity: 0.75;
  color: var(--ink);
  white-space: nowrap;
}
.rv-header__portal:hover {
  opacity: 1;
  color: var(--pencil);
}
.rv-header__theme {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border: none;
  background: transparent;
  color: var(--ink);
  opacity: 0.8;
  border-radius: 6px;
  cursor: pointer;
  transition: opacity 0.2s, background 0.2s;
}
.rv-header__theme:hover {
  opacity: 1;
  background: var(--border);
}
@media (max-width: 640px) {
  .rv-header {
    flex-wrap: wrap;
  }
}
</style>
