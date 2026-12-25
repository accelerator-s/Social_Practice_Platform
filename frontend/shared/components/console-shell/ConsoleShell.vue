<!-- 控制台通用壳：顶栏保留门户主导航，左侧导航仅管理当前控制台。 -->
<template>
  <div class="console">

    <BaseTopbar class="console__topbar">
      <a class="console__brand base-topbar__brand" :href="portalUrls.home">
        {{ $t("common.brand") }}
      </a>

      <nav
        class="console__portal-links base-topbar__primary"
        :aria-label="$t('common.console.portalNav')"
      >
        <a v-for="item in portalNav" :key="item.key" :href="item.url">
          {{ $t(item.key) }}
        </a>
      </nav>

      <div class="console__actions base-topbar__actions">
        <LanguageToggle class="console__language" />
        <TopbarNotificationLink class="compact-hide" :href="portalUrls.notifications" />

        <div
          class="base-topbar__account compact-hide"
          @keydown.esc.stop.prevent="closeAccountMenu"
          @focusout="onAccountFocusOut"
          @mouseleave="accountMenuOpen = false"
        >
          <button
            ref="accountTrigger"
            class="base-topbar__icon-action"
            type="button"
            :aria-label="$t('common.account.menu')"
            :aria-expanded="accountMenuOpen ? 'true' : 'false'"
            @click="accountMenuOpen = !accountMenuOpen"
          >
            <BaseIcon name="user-circle" :size="22" />
          </button>
          <transition name="topbar-menu">
            <div v-if="accountMenuOpen" class="base-topbar__menu">
              <a class="base-topbar__menu-item" :href="portalUrls.account">
                {{ $t("common.account.profile") }}
              </a>
              <a
                v-if="consoleSwitch"
                class="base-topbar__menu-item"
                :href="switchUrl"
              >{{ $t(consoleSwitch.key) }}</a>
              <a class="base-topbar__menu-item" :href="portalUrls.password">
                {{ $t("common.account.changePassword") }}
              </a>
              <button class="base-topbar__menu-item" type="button" @click="onLogout">
                {{ $t("common.account.logout") }}
              </button>
            </div>
          </transition>
        </div>

        <button
          class="base-topbar__icon-action compact-hide"
          type="button"
          :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')"
          @click="onToggleTheme"
        >
          <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="22" />
        </button>

        <button
          class="console__hamburger base-topbar__icon-action"
          type="button"
          :aria-label="drawerOpen ? $t('common.menu.close') : $t('common.menu.open')"
          @click="drawerOpen = !drawerOpen"
        >
          <BaseIcon :name="drawerOpen ? 'close' : 'menu'" :size="24" />
        </button>
      </div>
    </BaseTopbar>

    <div class="console__body">
      <aside class="console__sidebar smart-scrollbar" :aria-label="$t('common.console.nav')">
        <nav class="console__nav">
          <router-link class="console__identity" :to="$loc({ name: homeName })">
            {{ $t(brandKey) }}
          </router-link>
          <div v-for="group in navGroups" :key="group.caption" class="console__group">
            <p class="console__group-caption">{{ $t(group.caption) }}</p>
            <router-link
              v-for="item in group.items"
              :key="item.name"
              class="console__navlink"
              :class="{ 'console__navlink--current': isCurrent(item) }"
              :to="$loc({ name: item.name })"
            >
              <BaseIcon :name="item.icon" :size="18" />
              <span>{{ $t(item.key) }}</span>
            </router-link>
          </div>
        </nav>
      </aside>

      <main class="console__main smart-scrollbar">
        <slot />
      </main>
    </div>

    <transition name="console-drawer">
      <div v-if="drawerOpen" class="console__drawer" @click.self="drawerOpen = false">
        <nav class="console__drawer-panel smart-scrollbar">
          <LanguageToggle class="console__drawer-language" />
          <div class="console__group console__compact-actions">
            <a class="console__navlink" :href="portalUrls.account">{{ $t("common.account.profile") }}</a>
            <a class="console__navlink" :href="portalUrls.notifications">{{ $t("common.notifications") }}</a>
            <a class="console__navlink" :href="portalUrls.password">{{ $t("common.account.changePassword") }}</a>
            <a v-if="consoleSwitch" class="console__navlink" :href="switchUrl">{{ $t(consoleSwitch.key) }}</a>
            <button class="console__navlink" type="button" @click="onToggleTheme">{{ isDark ? $t("common.theme.toLight") : $t("common.theme.toDark") }}</button>
            <button class="console__navlink" type="button" @click="onLogout">{{ $t("common.account.logout") }}</button>
          </div>
          <div class="console__group">
            <p class="console__group-caption">{{ $t("common.console.portalNav") }}</p>
            <a
              v-for="item in portalNav"
              :key="item.key"
              class="console__navlink"
              :href="item.url"
            >{{ $t(item.key) }}</a>
          </div>
          <router-link
            class="console__identity"
            :to="$loc({ name: homeName })"
            @click.native="drawerOpen = false"
          >{{ $t(brandKey) }}</router-link>
          <div v-for="group in navGroups" :key="group.caption" class="console__group">
            <p class="console__group-caption">{{ $t(group.caption) }}</p>
            <router-link
              v-for="item in group.items"
              :key="item.name"
              class="console__navlink"
              :class="{ 'console__navlink--current': isCurrent(item) }"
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
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import LanguageToggle from "@shared/components/ui/LanguageToggle.vue";
import BaseTopbar from "@shared/components/navigation/BaseTopbar.vue";
import TopbarNotificationLink from "@shared/components/navigation/TopbarNotificationLink.vue";
import smartScrollbarMixin from "@shared/components/behaviors/smartScrollbarMixin.js";
import { crossAppUrl, goToAppRoute } from "@shared/navigation/app-links.js";
import { logout } from "@shared/data/account.js";
import { getTheme, toggleTheme, onThemeChange } from "@shared/theme.js";

export default {
  name: "ConsoleShell",
  components: { BaseIcon, LanguageToggle, BaseTopbar, TopbarNotificationLink },
  mixins: [smartScrollbarMixin],
  props: {
    // 品牌文案 i18n 键。
    brandKey: { type: String, required: true },
    // 品牌链接和「概览」都跳转到控制台首页。
    homeName: { type: String, required: true },
    // detailName 让详情页沿用列表的导航高亮。
    navGroups: { type: Array, required: true },
    // 可选：顶栏跨控制台切换入口 { key, target }（target 为 crossAppUrl 键）。
    consoleSwitch: { type: Object, default: null },
  },
  data() {
    return {
      isDark: getTheme() === "dark",
      drawerOpen: false,
      accountMenuOpen: false,
    };
  },
  computed: {
    locale() {
      return this.$route.params.locale;
    },
    portalUrls() {
      const options = { locale: this.locale };
      return {
        home: crossAppUrl("portalHome", options),
        projects: crossAppUrl("portalProjects", options),
        results: crossAppUrl("portalResults", options),
        workspace: crossAppUrl("workspaceProjects", options),
        notifications: crossAppUrl("portalNotifications", options),
        account: crossAppUrl("portalAccount", options),
        password: crossAppUrl("portalPassword", options),
      };
    },
    portalNav() {
      return [
        { key: "nav.home", url: this.portalUrls.home },
        { key: "nav.library", url: this.portalUrls.projects },
        { key: "nav.results", url: this.portalUrls.results },
        { key: "nav.myProjects", url: this.portalUrls.workspace },
      ];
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
      this.accountMenuOpen = false;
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
    isCurrent(item) {
      const { name } = this.$route;
      return name && (name === item.name || name === item.detailName);
    },
    closeAccountMenu() {
      this.accountMenuOpen = false;
      this.$refs.accountTrigger?.focus();
    },
    onAccountFocusOut(event) {
      if (!event.currentTarget.contains(event.relatedTarget)) this.accountMenuOpen = false;
    },
    onToggleTheme() {
      toggleTheme();
    },
    async onLogout() {
      await logout();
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
  grid-template-columns: minmax(0, 1fr) auto minmax(max-content, 1fr);
}
.console__brand {
  /* 窄屏英文标题较长时截断，避免把右侧操作挤出屏幕被裁切。 */
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
}
.console__portal-links {
  display: flex;
  align-self: stretch;
  gap: 0.4rem;
}
.console__portal-links a {
  display: inline-flex;
  align-items: center;
  height: 100%;
  padding: 0 0.8rem;
  color: var(--ink-secondary);
  font-size: 0.95rem;
  transition: color 0.2s;
}
.console__portal-links a:hover {
  color: var(--pencil);
}
.console__actions {
  flex-shrink: 0;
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
  background: var(--surface);
}
.console__group + .console__group {
  margin-top: 1.4rem;
}
.console__identity {
  display: block;
  margin: 0 0.6rem 1.4rem;
  color: var(--ink);
  font-size: 1rem;
  font-weight: 700;
}
.console__identity:hover,
.console__identity.router-link-exact-active {
  color: var(--pencil);
}
.console__group-caption {
  font-size: 0.72rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--ink-secondary);
  padding: 0 0.6rem;
  margin-bottom: 0.5rem;
}
.console__navlink {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  padding: 0.55rem 0.6rem;
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--ink-secondary);
  transition: color 0.2s, background 0.2s;
}
.console__navlink:hover {
  color: var(--pencil);
  background: var(--paper);
}
.console__navlink--current {
  color: var(--pencil);
  background: var(--accent-soft);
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
.console__drawer-language {
  margin-bottom: 1.5rem;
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
  .console__portal-links {
    display: none;
  }
  /* 窄屏收紧顶栏内边距与操作间距，给标题与右侧按钮留出更多横向空间。 */
  .console__topbar {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 0.5rem;
  }
  .console__actions {
    grid-column: 2;
    gap: 0.5rem;
  }
}

@media (max-width: 36rem) {
  .console__language {
    display: none;
  }
}
.console__compact-actions { display: none; }
.console__compact-actions button { border: 0; background: transparent; font: inherit; text-align: left; }
@media (max-width: 26rem) {
  .compact-hide { display: none; }
  .console__compact-actions { display: block; }
}
</style>
