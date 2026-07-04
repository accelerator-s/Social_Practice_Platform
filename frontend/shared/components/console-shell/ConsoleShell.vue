<!-- 控制台通用壳：顶栏 + 左侧分组选项卡 + 内容插槽。admin 与 superadmin 复用。
     顶栏放品牌、（可选）控制台切换、语言、返回平台、主题、退出；
     左侧按 navGroups 渲染分组导航，窄屏折叠为抽屉。 -->
<template>
  <div class="console">
    <PaperBackdrop />

    <header class="console__topbar">
      <button
        class="console__icon-btn console__hamburger"
        type="button"
        :aria-label="drawerOpen ? $t('common.menu.close') : $t('common.menu.open')"
        @click="drawerOpen = !drawerOpen"
      >
        <BaseIcon :name="drawerOpen ? 'close' : 'menu'" :size="22" />
      </button>

      <router-link class="console__brand" :to="$loc({ name: homeName })">
        {{ $t(brandKey) }}
      </router-link>

      <div class="console__actions">
        <a
          v-if="consoleSwitch"
          class="console__link"
          :href="switchUrl"
        >{{ $t(consoleSwitch.key) }}</a>
        <LanguageToggle />
        <a class="console__link" :href="portalUrl">{{ $t("common.console.backToPortal") }}</a>
        <button
          class="console__icon-btn"
          type="button"
          :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')"
          @click="onToggleTheme"
        >
          <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="20" />
        </button>
        <button class="console__logout" type="button" @click="onLogout">
          {{ $t("common.account.logout") }}
        </button>
      </div>
    </header>

    <div class="console__body">
      <aside class="console__sidebar" :aria-label="$t('common.console.nav')">
        <nav class="console__nav">
          <div v-for="group in navGroups" :key="group.caption" class="console__group">
            <p class="console__group-caption">{{ $t(group.caption) }}</p>
            <router-link
              v-for="item in group.items"
              :key="item.name"
              class="console__navlink"
              :to="$loc({ name: item.name })"
            >
              <BaseIcon :name="item.icon" :size="18" />
              <span>{{ $t(item.key) }}</span>
            </router-link>
          </div>
        </nav>
      </aside>

      <main class="console__main">
        <slot />
      </main>
    </div>

    <transition name="console-drawer">
      <div v-if="drawerOpen" class="console__drawer" @click.self="drawerOpen = false">
        <nav class="console__drawer-panel">
          <div v-for="group in navGroups" :key="group.caption" class="console__group">
            <p class="console__group-caption">{{ $t(group.caption) }}</p>
            <router-link
              v-for="item in group.items"
              :key="item.name"
              class="console__navlink"
              :to="$loc({ name: item.name })"
              @click.native="drawerOpen = false"
            >
              <BaseIcon :name="item.icon" :size="18" />
              <span>{{ $t(item.key) }}</span>
            </router-link>
          </div>
        </nav>
      </div>
    </transition>
  </div>
</template>

<script>
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import LanguageToggle from "@shared/components/ui/LanguageToggle.vue";
import { crossAppUrl, goToAppRoute } from "@shared/navigation/app-links.js";
import { mockLogout } from "@shared/data/account.js";
import { getTheme, toggleTheme, onThemeChange } from "@shared/theme.js";

export default {
  name: "ConsoleShell",
  components: { PaperBackdrop, BaseIcon, LanguageToggle },
  props: {
    // 品牌文案 i18n 键。
    brandKey: { type: String, required: true },
    // 品牌链接与「概览」落点的路由名（各控制台的首页）。
    homeName: { type: String, required: true },
    // 左侧分组导航：[{ caption, items: [{ name, key, icon }] }]。
    navGroups: { type: Array, required: true },
    // 可选：顶栏跨控制台切换入口 { key, target }（target 为 crossAppUrl 键）。
    consoleSwitch: { type: Object, default: null },
  },
  data() {
    return { isDark: getTheme() === "dark", drawerOpen: false };
  },
  computed: {
    locale() {
      return this.$route.params.locale;
    },
    portalUrl() {
      return crossAppUrl("portalHome", { locale: this.locale });
    },
    switchUrl() {
      return this.consoleSwitch
        ? crossAppUrl(this.consoleSwitch.target, { locale: this.locale })
        : null;
    },
  },
  watch: {
    $route() {
      this.drawerOpen = false;
    },
  },
  mounted() {
    this._offTheme = onThemeChange((t) => {
      this.isDark = t === "dark";
    });
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
  },
  methods: {
    onToggleTheme() {
      toggleTheme();
    },
    async onLogout() {
      await mockLogout();
      goToAppRoute("login", { locale: this.locale });
    },
  },
};
</script>

<style scoped>
/* 壳整体锁定为一屏高的纵向 flex：顶栏固定，下方 body 占满余高，
   侧栏与主内容各自内部滚动，右侧内容据自身高度自动出滚动条。100dvh 兼顾移动端动态工具栏。 */
.console {
  position: relative;
  height: 100vh;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.console__topbar {
  position: relative;
  z-index: 10;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 0.9rem 1.6rem;
  background: color-mix(in srgb, var(--paper) 82%, transparent);
  border-bottom: 1px solid var(--border);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}
.console__brand {
  font-family: "ShipleyRegular", serif;
  font-size: 1.2rem;
  letter-spacing: 0.05em;
  color: var(--ink);
  white-space: nowrap;
  margin-right: auto;
  /* 窄屏英文标题较长时截断，避免把右侧操作挤出屏幕被裁切。 */
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}
.console__actions {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  flex-shrink: 0;
}
.console__link {
  font-size: 0.82rem;
  opacity: 0.75;
  color: var(--ink);
  white-space: nowrap;
}
.console__link:hover {
  opacity: 1;
  color: var(--pencil);
}
.console__icon-btn {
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
.console__icon-btn:hover {
  opacity: 1;
  background: var(--border);
}
.console__logout {
  font-family: inherit;
  font-size: 0.82rem;
  padding: 0.4rem 0.85rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: transparent;
  color: var(--ink);
  cursor: pointer;
  white-space: nowrap;
  transition: color 0.2s, border-color 0.2s;
}
.console__logout:hover {
  color: var(--pencil);
  border-color: var(--pencil);
}
.console__hamburger {
  display: none;
}
.console__body {
  position: relative;
  z-index: 1;
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}
.console__sidebar {
  width: 15rem;
  height: 100%;
  overflow-y: auto;
  padding: 1.4rem 0.9rem;
  border-right: 1px solid var(--border);
  background: color-mix(in srgb, var(--surface) 60%, transparent);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}
/* 侧栏与主内容的滚动条走主题色：滑块用 pencil 半透明，随亮暗自动切换。 */
.console__sidebar,
.console__main {
  scrollbar-width: thin;
  scrollbar-color: color-mix(in srgb, var(--pencil) 45%, transparent) transparent;
}
.console__sidebar::-webkit-scrollbar,
.console__main::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}
.console__sidebar::-webkit-scrollbar-track,
.console__main::-webkit-scrollbar-track {
  background: transparent;
}
.console__sidebar::-webkit-scrollbar-thumb,
.console__main::-webkit-scrollbar-thumb {
  background: color-mix(in srgb, var(--pencil) 40%, transparent);
  border-radius: 999px;
  border: 2px solid transparent;
  background-clip: padding-box;
}
.console__sidebar::-webkit-scrollbar-thumb:hover,
.console__main::-webkit-scrollbar-thumb:hover {
  background: color-mix(in srgb, var(--pencil) 65%, transparent);
  background-clip: padding-box;
}
.console__group + .console__group {
  margin-top: 1.4rem;
}
.console__group-caption {
  font-size: 0.72rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  opacity: 0.5;
  padding: 0 0.6rem;
  margin-bottom: 0.5rem;
}
.console__navlink {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  padding: 0.55rem 0.6rem;
  border-radius: 6px;
  font-size: 0.9rem;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
  transition: color 0.2s, background 0.2s;
}
.console__navlink:hover {
  color: var(--pencil);
  background: color-mix(in srgb, var(--border) 60%, transparent);
}
.console__navlink.router-link-exact-active {
  color: var(--pencil);
  background: color-mix(in srgb, var(--border) 80%, transparent);
}
.console__main {
  flex: 1;
  min-width: 0;
  min-height: 0;
  overflow-y: auto;
}
.console__drawer {
  position: fixed;
  inset: 0;
  z-index: 19;
  background: var(--shadow);
}
.console__drawer-panel {
  position: absolute;
  top: 0;
  left: 0;
  width: min(78vw, 16rem);
  height: 100%;
  overflow-y: auto;
  padding: 4.6rem 0.9rem 2rem;
  background: var(--surface);
  box-shadow: 8px 0 30px var(--shadow);
}
.console-drawer-enter-active,
.console-drawer-leave-active {
  transition: opacity 0.25s;
}
.console-drawer-enter,
.console-drawer-leave-to {
  opacity: 0;
}
@media (max-width: 52rem) {
  .console__hamburger {
    display: inline-flex;
  }
  .console__sidebar {
    display: none;
  }
  .console__link {
    display: none;
  }
  /* 窄屏收紧顶栏内边距与操作间距，给标题与右侧按钮留出更多横向空间。 */
  .console__topbar {
    gap: 0.5rem;
    padding: 0.8rem 1rem;
  }
  .console__actions {
    gap: 0.5rem;
  }
}
</style>
