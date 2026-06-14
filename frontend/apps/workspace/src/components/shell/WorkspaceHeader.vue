<!-- 工作台顶栏 —— 品牌 + 返回首页链接 + 主题切换。纯 CSS，不含 3D。
     跨应用跳转用普通 <a href>（dev 指向 portal 端口，prod 指向路径前缀），非 router-link。 -->
<template>
  <header class="ws-header">
    <router-link class="ws-header__brand" :to="{ name: 'WorkspaceDashboard' }">
      交我实践 · 项目工作台
    </router-link>
    <div class="ws-header__actions">
      <a class="ws-header__portal" :href="portalUrl">返回平台首页</a>
      <button
        class="ws-header__theme"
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

export default {
  name: "WorkspaceHeader",
  components: { BaseIcon },
  data() {
    return { isDark: getTheme() === "dark" };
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
.ws-header {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem 2rem;
  background: color-mix(in srgb, var(--paper) 82%, transparent);
  border-bottom: 1px solid var(--border);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}
.ws-header__brand {
  font-family: "ShipleyRegular", serif;
  font-size: 1.2rem;
  letter-spacing: 0.05em;
  color: var(--ink);
}
.ws-header__actions {
  display: flex;
  align-items: center;
  gap: 1rem;
}
.ws-header__portal {
  font-size: 0.82rem;
  opacity: 0.75;
  color: var(--ink);
}
.ws-header__portal:hover {
  opacity: 1;
  color: var(--pencil);
}
.ws-header__theme {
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
.ws-header__theme:hover {
  opacity: 1;
  background: var(--border);
}
</style>
