<template>
  <BaseTopbar
    tag="nav"
    :surface="!isMapPage"
    class="app-menu"
    :class="{ 'is-scrolled': isScrolled, 'not-map-page': !isMapPage, 'is-dark': isDark }"
  >
    <router-link class="brand base-topbar__brand" :to="$loc({ name: $routes.portal.home })">{{ brandText }}</router-link>

    <div class="links desktop base-topbar__primary">
      <router-link :to="$loc({ name: $routes.portal.home })">{{ $t("nav.home") }}</router-link>
      <router-link :to="$loc({ name: $routes.portal.projects.list })">{{ $t("nav.library") }}</router-link>
      <router-link :to="$loc({ name: $routes.portal.results.list })">{{ $t("nav.results") }}</router-link>
      <router-link :to="$loc({ name: $routes.workspace.projects.list })">{{ $t("nav.myProjects") }}</router-link>
    </div>

    <div class="actions base-topbar__actions">
      <LanguageToggle class="desktop-language" />

      <TopbarNotificationLink class="compact-hide"
        :to="$loc({ name: $routes.portal.notifications })"
      />

      <div
        class="account-menu base-topbar__account compact-hide"
        @keydown.esc.stop.prevent="closeAccountMenu"
        @focusout="onAccountFocusOut"
        @mouseleave="accountMenuOpen = false"
      >
        <button
          class="icon-btn base-topbar__icon-action"
          type="button"
          :aria-label="$t('common.account.menu')"
          :aria-expanded="accountMenuOpen ? 'true' : 'false'"
          ref="accountTrigger"
          @click="accountMenuOpen = !accountMenuOpen"
        >
          <BaseIcon name="user-circle" :size="22" />
        </button>
        <transition name="topbar-menu">
          <div v-if="accountMenuOpen" class="base-topbar__menu">
            <router-link
              class="base-topbar__menu-item"
              :to="$loc({ name: $routes.portal.account.profile })"
              @click.native="accountMenuOpen = false"
            >
              {{ $t("common.account.profile") }}
            </router-link>
            <a
              v-for="entry in consoleEntries"
              :key="entry.key"
              class="base-topbar__menu-item"
              :href="entry.url"
            >{{ $t(entry.key) }}</a>
            <button
              class="base-topbar__menu-item"
              type="button"
              @click="onChangePassword"
            >
              {{ $t("common.account.changePassword") }}
            </button>
            <button class="base-topbar__menu-item" type="button" @click="onLogout">{{ $t("common.account.logout") }}</button>
          </div>
        </transition>
      </div>

      <button
        class="icon-btn base-topbar__icon-action compact-hide"
        type="button"
        :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')"
        @click="onToggleTheme"
      >
        <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="22" />
      </button>

      <button
        class="icon-btn base-topbar__icon-action mobile"
        type="button"
        :aria-label="drawerOpen ? $t('common.menu.close') : $t('common.menu.open')"
        @click="drawerOpen = !drawerOpen"
      >
        <BaseIcon :name="drawerOpen ? 'close' : 'menu'" :size="24" />
      </button>
    </div>

    <transition name="drawer">
      <div v-if="drawerOpen" class="drawer" @click.self="drawerOpen = false">
        <div class="drawer-panel">
          <LanguageToggle />
          <button type="button" class="drawer-action" @click="onToggleTheme">{{ isDark ? $t("common.theme.toLight") : $t("common.theme.toDark") }}</button>
          <router-link :to="$loc({ name: $routes.portal.home })" @click.native="drawerOpen = false">
            {{ $t("nav.home") }}
          </router-link>
          <router-link :to="$loc({ name: $routes.portal.projects.list })" @click.native="drawerOpen = false">
            {{ $t("nav.library") }}
          </router-link>
          <router-link :to="$loc({ name: $routes.portal.results.list })" @click.native="drawerOpen = false">
            {{ $t("nav.results") }}
          </router-link>
          <router-link :to="$loc({ name: $routes.workspace.projects.list })" @click.native="drawerOpen = false">
            {{ $t("nav.myProjects") }}
          </router-link>
          <router-link :to="$loc({ name: $routes.portal.account.profile })" @click.native="drawerOpen = false">
            {{ $t("common.account.profile") }}
          </router-link>
          <a v-for="entry in consoleEntries" :key="entry.key" :href="entry.url">{{ $t(entry.key) }}</a>
          <button type="button" class="drawer-action" @click="onChangePassword">{{ $t("common.account.changePassword") }}</button>
          <router-link :to="$loc({ name: $routes.portal.notifications })" @click.native="drawerOpen = false">
            {{ $t("common.notifications") }}
          </router-link>
          <button type="button" class="drawer-action" @click="onLogout">{{ $t("common.account.logout") }}</button>
        </div>
      </div>
    </transition>
  </BaseTopbar>
</template>

<script>
import BaseIcon from "../ui/BaseIcon.vue";
import LanguageToggle from "../ui/LanguageToggle.vue";
import BaseTopbar from "./BaseTopbar.vue";
import TopbarNotificationLink from "./TopbarNotificationLink.vue";
import { getTheme, toggleTheme, onThemeChange } from "../../theme.js";
import { logout, getRole } from "../../data/account.js";
import { goToAppRoute } from "../../navigation/app-links.js";
import { consoleEntriesFor } from "../../navigation/console-entries.js";
import { ROUTE } from "../../router/route-names.js";

export default {
  name: "AppMenu",
  components: { BaseIcon, LanguageToggle, BaseTopbar, TopbarNotificationLink },
  data() {
    return {
      isDark: getTheme() === "dark",
      drawerOpen: false,
      isScrolled: false,
      accountMenuOpen: false,
    };
  },
  computed: {
    brandText() {
      return this.$t("common.brand");
    },
    isMapPage() {
      return this.$route.name === ROUTE.portal.home;
    },
    consoleEntries() {
      return consoleEntriesFor(getRole(), this.$route.params.locale);
    },
  },
  mounted() {
    this._offTheme = onThemeChange((t) => {
      this.isDark = t === "dark";
    });
    window.addEventListener("scroll", this.onScroll, true);
    this.onScroll();
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
    window.removeEventListener("scroll", this.onScroll, true);
    window.removeEventListener("keydown", this.onDrawerKey);
  },
  watch: {
    drawerOpen(open) {
      if (open) window.addEventListener("keydown", this.onDrawerKey);
      else window.removeEventListener("keydown", this.onDrawerKey);
    },
    $route() {
      this.drawerOpen = false;
      this.accountMenuOpen = false;
      this.$nextTick(() => {
        this.onScroll();
      });
    },
  },
  methods: {
    onDrawerKey(event) {
      if (event.key === "Escape") this.drawerOpen = false;
    },
    closeAccountMenu() {
      this.accountMenuOpen = false;
      this.$refs.accountTrigger.focus();
    },
    onAccountFocusOut(event) {
      if (!event.currentTarget.contains(event.relatedTarget)) this.accountMenuOpen = false;
    },
    onToggleTheme() {
      toggleTheme();
    },
    onChangePassword() {
      this.accountMenuOpen = false;
      this.drawerOpen = false;
      this.$router.push(this.$loc({ name: ROUTE.portal.account.password })).catch(() => {});
    },
    async onLogout() {
      await logout();
      this.accountMenuOpen = false;
      this.drawerOpen = false;
      goToAppRoute("login", { locale: this.$route.params.locale });
    },
    onScroll(e) {
      if (e && e.target && e.target.classList && e.target.classList.contains("page-layer")) {
        this.isScrolled = e.target.scrollTop > 10;
      } else {
        const pageLayer = document.querySelector(".page-layer");
        this.isScrolled = pageLayer ? pageLayer.scrollTop > 10 : false;
      }
    },
  },
};
</script>

<style scoped>
.app-menu {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 20;
  pointer-events: none;
  transition: background-color 0.3s ease, backdrop-filter 0.3s ease, box-shadow 0.3s ease;
}
.app-menu.is-scrolled:not(.not-map-page) {
  background-color: color-mix(in srgb, var(--paper) 76%, transparent);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  box-shadow: 0 4px 12px var(--shadow);
  pointer-events: auto;
}
.app-menu.is-dark.is-scrolled:not(.not-map-page) {
  background-color: color-mix(in srgb, var(--paper) 78%, transparent);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.42);
}
/* 非地图页由共享顶栏提供实心底色与分隔线。 */
.app-menu.not-map-page {
  pointer-events: auto;
  backdrop-filter: none;
  -webkit-backdrop-filter: none;
  box-shadow: none;
}
.brand,
.links a,
.icon-btn,
.lang-toggle,
.account-menu {
  pointer-events: auto;
}
.links {
  display: flex;
  gap: 1.6rem;
}
.links a {
  font-size: 0.85rem;
  letter-spacing: 0.15em;
  color: var(--ink);
  opacity: 0.7;
  transition: opacity 0.2s, color 0.2s;
}
.links a:hover,
.links a.router-link-exact-active {
  opacity: 1;
  color: var(--pencil);
}
/* 非地图页链接：全高排布，激活项 2px 绿下划线贴栏底。 */
.app-menu.not-map-page .links {
  align-self: stretch;
  gap: 0.4rem;
}
.app-menu.not-map-page .links a {
  position: relative;
  display: inline-flex;
  align-items: center;
  height: 100%;
  padding: 0 0.8rem;
  font-size: 0.95rem;
  letter-spacing: 0;
  color: var(--ink-secondary);
  opacity: 1;
}
.app-menu.not-map-page .links a:hover,
.app-menu.not-map-page .links a.router-link-exact-active {
  color: var(--pencil);
}
.app-menu.not-map-page .links a.router-link-exact-active::after {
  content: "";
  position: absolute;
  left: 0.8rem;
  right: 0.8rem;
  bottom: -1px;
  height: 2px;
  background: var(--pencil);
}
.icon-btn {
  pointer-events: auto;
}
/* 抽屉打开后关闭按钮仍要露在面板上方，否则只能点遮罩关闭。 */
.icon-btn.mobile {
  display: none;
  position: relative;
  z-index: 21;
}

.drawer {
  position: fixed;
  inset: 0;
  z-index: 19;
  background: var(--shadow);
  pointer-events: auto;
}
.drawer-panel {
  position: absolute;
  top: 0;
  right: 0;
  width: min(72vw, 18rem);
  height: 100%;
  background: var(--surface);
  box-shadow: -8px 0 30px var(--shadow);
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  padding: 5rem 1.6rem 2rem;
}
.drawer-panel a,
.drawer-action {
  pointer-events: auto;
  padding: 0.9rem 0.4rem;
  font-size: 1rem;
  letter-spacing: 0.1em;
  color: var(--ink);
  border-bottom: 1px solid var(--border);
  transition: color 0.18s ease, transform 0.16s ease;
}
.drawer-action:hover {
  transform: translateX(3px);
}
.drawer-action {
  background: transparent;
  text-align: left;
  border: none;
  border-bottom: 1px solid var(--border);
}
.drawer-panel a.router-link-exact-active {
  color: var(--pencil);
}
.drawer-enter-active,
.drawer-leave-active {
  transition: opacity 0.25s;
}
.drawer-enter,
.drawer-leave-to {
  opacity: 0;
}

@media (max-width: 48rem) {
  .app-menu {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 0.35rem;
    padding: 0.8rem 1rem;
  }
  .app-menu.not-map-page { padding-block: 0; }
  .brand {
    max-width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: clamp(0.9rem, 3.9vw, 1.05rem);
    letter-spacing: 0.02em;
  }
  .actions { grid-column: 2; gap: 0; }
  .desktop-language { display: none; }
  .links.desktop {
    display: none;
  }
  .icon-btn.mobile {
    display: inline-flex;
  }
}
@media (max-width: 20rem) {
  .compact-hide { display: none; }
  .app-menu .brand { max-width: 100%; }
}
</style>
