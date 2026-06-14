<!-- 审核控制台顶栏 —— 品牌 + 主导航 + 返回平台首页 + 主题切换。纯 CSS，不含 3D。
     跨应用跳转用普通 <a href>（dev 指向 portal 端口，prod 指向路径前缀），非 router-link。 -->
<template>
  <header class="rv-header">
    <router-link class="rv-header__brand" :to="{ name: 'ReviewDashboard' }">
      审核控制台
    </router-link>
    <nav class="rv-header__nav">
      <router-link
        v-for="link in links"
        :key="link.name"
        class="rv-header__link"
        :to="{ name: link.name }"
      >
        {{ link.label }}
      </router-link>
    </nav>
    <div class="rv-header__actions">
      <a class="rv-header__portal" :href="portalUrl">返回平台首页</a>
      <button
        class="rv-header__theme"
        type="button"
        :aria-label="isDark ? '切换到亮色' : '切换到暗色'"
        @click="onToggle"
      >
        <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="20" />
      </button>
    </div>
  </header>
</template>

<script>
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import { getTheme, toggleTheme, onThemeChange } from "@shared/theme.js";

const LINKS = [
  { name: "ReviewDashboard", label: "首页" },
  { name: "ProjectReviewList", label: "项目审核" },
  { name: "OutcomeReviewList", label: "成果审核" },
  { name: "ReviewGovernance", label: "治理" },
  { name: "ReviewRecords", label: "审核记录" },
];

export default {
  name: "ReviewHeader",
  components: { BaseIcon },
  data() {
    return { isDark: getTheme() === "dark", links: LINKS };
  },
  computed: {
    // dev：portal 跑在 5173；prod：部署在站点根。跨应用为整页跳转，非 SPA 路由。
    portalUrl() {
      return import.meta.env.DEV ? "http://localhost:5173/zh" : "/zh";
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
