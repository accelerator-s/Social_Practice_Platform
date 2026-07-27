<template>
  <nav
    class="app-menu"
    :class="{ 'is-scrolled': isScrolled, 'not-map-page': !isMapPage, 'is-dark': isDark }"
  >
    <router-link class="brand" :to="$loc({ name: $routes.portal.home })">{{ brandText }}</router-link>

    <div class="links desktop">
      <router-link :to="$loc({ name: $routes.portal.home })">{{ $t("nav.home") }}</router-link>
      <router-link :to="$loc({ name: $routes.portal.projects.list })">{{ $t("nav.library") }}</router-link>
      <router-link :to="$loc({ name: $routes.portal.results.list })">{{ $t("nav.results") }}</router-link>
      <router-link :to="$loc({ name: $routes.workspace.projects.list })">{{ $t("nav.myProjects") }}</router-link>
    </div>

    <div class="actions">
      <LanguageToggle />

      <router-link
        class="icon-btn"
        :to="$loc({ name: $routes.portal.notifications })"
        :aria-label="$t('common.notifications')"
      >
        <BaseIcon name="bell" :size="22" />
        <span v-if="unreadCount" class="notification-badge">{{ unreadLabel }}</span>
      </router-link>

      <div
        class="account-menu"
        @mouseenter="accountMenuOpen = true"
        @mouseleave="accountMenuOpen = false"
      >
        <button
          class="icon-btn"
          type="button"
          :aria-label="$t('common.account.menu')"
          :aria-expanded="accountMenuOpen ? 'true' : 'false'"
          @click="accountMenuOpen = true"
        >
          <BaseIcon name="user-circle" :size="22" />
        </button>
        <transition name="account-pop">
          <div v-if="accountMenuOpen" class="account-menu__panel">
            <router-link
              class="account-menu__item"
              :to="$loc({ name: $routes.portal.account.profile })"
              @click.native="accountMenuOpen = false"
            >
              {{ $t("common.account.profile") }}
            </router-link>
            <a
              v-for="entry in consoleEntries"
              :key="entry.key"
              class="account-menu__item"
              :href="entry.url"
            >{{ $t(entry.key) }}</a>
            <button
              class="account-menu__item"
              type="button"
              @click="onChangePassword"
            >
              {{ $t("common.account.changePassword") }}
            </button>
            <button class="account-menu__item" type="button" @click="onLogout">{{ $t("common.account.logout") }}</button>
          </div>
        </transition>
      </div>

      <button
        class="icon-btn"
        type="button"
        :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')"
        @click="onToggleTheme"
      >
        <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="22" />
      </button>

      <button
        class="icon-btn mobile"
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
  </nav>
</template>

<script>
import BaseIcon from "../ui/BaseIcon.vue";
import LanguageToggle from "../ui/LanguageToggle.vue";
import { getTheme, toggleTheme, onThemeChange } from "../../theme.js";
import { logout, getRole, fetchUnreadCount } from "../../data/account.js";
import { goToAppRoute } from "../../navigation/app-links.js";
import { consoleEntriesFor } from "../../navigation/console-entries.js";
import { ROUTE } from "../../router/route-names.js";

export default {
  name: "AppMenu",
  components: { BaseIcon, LanguageToggle },
  data() {
    return {
      isDark: getTheme() === "dark",
      drawerOpen: false,
      isScrolled: false,
      accountMenuOpen: false,
      unreadCount: 0,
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
    unreadLabel() {
      return this.unreadCount > 99 ? "99+" : String(this.unreadCount);
    },
  },
  mounted() {
    this._offTheme = onThemeChange((t) => {
      this.isDark = t === "dark";
    });
    window.addEventListener("scroll", this.onScroll, true);
    this.onScroll();
    this.refreshUnreadCount();
    window.addEventListener("focus", this.refreshUnreadCount);
    window.addEventListener("social-practice-notifications-updated", this.refreshUnreadCount);
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
    window.removeEventListener("scroll", this.onScroll, true);
    window.removeEventListener("focus", this.refreshUnreadCount);
    window.removeEventListener("social-practice-notifications-updated", this.refreshUnreadCount);
  },
  watch: {
    $route() {
      this.drawerOpen = false;
      this.accountMenuOpen = false;
      this.$nextTick(() => {
        this.onScroll();
      });
    },
  },
  methods: {
    async refreshUnreadCount() {
      try { this.unreadCount = await fetchUnreadCount(); } catch (e) { this.unreadCount = 0; }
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
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 1.2rem 2rem;
  pointer-events: none;
  transition: background-color 0.3s ease, backdrop-filter 0.3s ease, box-shadow 0.3s ease;
}
.app-menu.is-scrolled {
  background-color: color-mix(in srgb, var(--paper) 76%, transparent);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  box-shadow: 0 4px 12px var(--shadow);
  pointer-events: auto;
}
.app-menu.is-dark.is-scrolled {
  background-color: color-mix(in srgb, var(--paper) 78%, transparent);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.42);
}
/* 非地图页：实心 64px 顶栏 + 底边框；地图页保留上方的悬浮/毛玻璃形态。 */
.app-menu.not-map-page,
.app-menu.not-map-page.is-scrolled {
  height: 64px;
  padding: 0 2rem;
  pointer-events: auto;
  background-color: var(--surface);
  border-bottom: 1px solid var(--border);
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
.brand {
  font-weight: 700;
  font-size: 1.1rem;
  letter-spacing: 0.06em;
  color: var(--ink);
  white-space: nowrap;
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
.actions {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.icon-btn {
  position: relative;
  pointer-events: auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: none;
  background: transparent;
  color: var(--ink);
  opacity: 0.8;
  border-radius: 6px;
  transition: opacity 0.2s, background 0.2s;
}
.notification-badge {
  position: absolute;
  top: 2px;
  right: 0;
  min-width: 1.1rem;
  height: 1.1rem;
  padding: 0 0.25rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: var(--danger);
  color: white;
  font-size: 0.65rem;
  line-height: 1;
}
.icon-btn:hover {
  opacity: 1;
  background: var(--accent-soft);
}
.account-menu {
  position: relative;
}
.account-menu__panel {
  position: absolute;
  top: calc(100% + 0.45rem);
  right: 0;
  width: 8.8rem;
  padding: 0.35rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 10px;
  box-shadow: 0 8px 24px var(--shadow);
}
.account-menu__panel::before {
  content: "";
  position: absolute;
  right: 0;
  bottom: 100%;
  width: 100%;
  height: 0.45rem;
}
.account-menu__item {
  display: flex;
  width: 100%;
  align-items: center;
  padding: 0.62rem 0.75rem;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink);
  font-size: 0.9rem;
  letter-spacing: 0.06em;
  text-align: left;
}
.account-menu__item:hover {
  color: var(--pencil);
  background: var(--accent-soft);
}
.account-pop-enter-active,
.account-pop-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.account-pop-enter,
.account-pop-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
.icon-btn.mobile {
  display: none;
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
    padding: 0.8rem 1rem;
  }
  .app-menu.not-map-page,
  .app-menu.not-map-page.is-scrolled {
    padding: 0 1rem;
  }
  .brand {
    max-width: calc(100vw - 7.5rem);
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: clamp(0.9rem, 3.9vw, 1.05rem);
    letter-spacing: 0.02em;
  }
  .links.desktop {
    display: none;
  }
  .icon-btn.mobile {
    display: inline-flex;
  }
}
</style>
