<template>
  <nav
    class="app-menu"
    :class="{ 'is-scrolled': isScrolled, 'not-map-page': !isMapPage, 'is-dark': isDark }"
  >
    <router-link class="brand" :to="{ name: 'Home' }">交我实践·知行山海</router-link>

    <!-- 桌面内联链接 -->
    <div class="links desktop">
      <router-link :to="{ name: 'Home' }">{{ $t("nav.home") }}</router-link>
      <router-link :to="{ name: 'ProjectLibrary' }">{{
        $t("nav.library")
      }}</router-link>
      <router-link :to="{ name: 'PublicResults' }">成果库</router-link>
      <router-link :to="{ name: 'StudentDashboard' }">学生面板</router-link>
    </div>

    <div class="actions">
      <router-link
        class="icon-btn"
        :to="{ name: 'NotificationCenter' }"
        aria-label="通知中心"
      >
        <BaseIcon name="bell" :size="22" />
      </router-link>

      <router-link
        class="icon-btn"
        :to="{ name: 'AccountCenter' }"
        aria-label="用户中心"
      >
        <BaseIcon name="user-circle" :size="22" />
      </router-link>

      <button
        class="icon-btn"
        type="button"
        :aria-label="isDark ? '切换到亮色' : '切换到暗色'"
        @click="onToggleTheme"
      >
        <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="22" />
      </button>

      <!-- 移动端汉堡 -->
      <button
        class="icon-btn mobile"
        type="button"
        :aria-label="drawerOpen ? '关闭菜单' : '打开菜单'"
        @click="drawerOpen = !drawerOpen"
      >
        <BaseIcon :name="drawerOpen ? 'close' : 'menu'" :size="24" />
      </button>
    </div>

    <!-- 移动端抽屉 -->
    <transition name="drawer">
      <div v-if="drawerOpen" class="drawer" @click.self="drawerOpen = false">
        <div class="drawer-panel">
          <router-link :to="{ name: 'Home' }" @click.native="drawerOpen = false">{{
            $t("nav.home")
          }}</router-link>
          <router-link
            :to="{ name: 'ProjectLibrary' }"
            @click.native="drawerOpen = false"
            >{{ $t("nav.library") }}</router-link
          >
          <router-link
            :to="{ name: 'PublicResults' }"
            @click.native="drawerOpen = false"
            >成果库</router-link
          >
          <router-link
            :to="{ name: 'StudentDashboard' }"
            @click.native="drawerOpen = false"
            >学生面板</router-link
          >
          <router-link
            :to="{ name: 'AccountCenter' }"
            @click.native="drawerOpen = false"
            >用户中心</router-link
          >
          <router-link
            :to="{ name: 'NotificationCenter' }"
            @click.native="drawerOpen = false"
            >通知中心</router-link
          >
        </div>
      </div>
    </transition>
  </nav>
</template>

<script>
// 持久顶部菜单：桌面内联链接；移动端汉堡抽屉。含亮/暗主题切换按钮。
import BaseIcon from "../ui/BaseIcon.vue";
import { getTheme, toggleTheme, onThemeChange } from "../../theme.js";

export default {
  name: "AppMenu",
  components: { BaseIcon },
  data() {
    return { isDark: getTheme() === "dark", drawerOpen: false, isScrolled: false };
  },
  computed: {
    isMapPage() {
      return this.$route.name === "Home";
    },
  },
  mounted() {
    this._offTheme = onThemeChange((t) => {
      this.isDark = t === "dark";
    });
    // Use capture phase because 'scroll' doesn't bubble, and we need to catch it from .page-layer
    window.addEventListener("scroll", this.onScroll, true);
    this.onScroll(); // initial check
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
    window.removeEventListener("scroll", this.onScroll, true);
  },
  watch: {
    $route() {
      this.drawerOpen = false;
      this.$nextTick(() => {
        this.onScroll();
      });
    },
  },
  methods: {
    onToggleTheme() {
      toggleTheme();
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
  background-color: rgba(241, 245, 232, 0.75);
  background-color: color-mix(in srgb, var(--paper) 76%, transparent);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  box-shadow: 0 4px 12px var(--shadow);
  pointer-events: auto; /* enable clicks on the background when scrolled */
}

.app-menu.is-dark.is-scrolled {
  background-color: rgba(17, 26, 19, 0.78);
  background-color: color-mix(in srgb, var(--paper) 78%, transparent);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.42);
}
.brand,
.links a,
.icon-btn {
  pointer-events: auto;
}
.brand {
  font-family: "ShipleyRegular", serif;
  font-size: 1.1rem;
  letter-spacing: 0.06em;
  color: var(--ink);
  white-space: nowrap;
  transition: font-size 0.4s cubic-bezier(0.25, 1, 0.5, 1);
}
.app-menu.not-map-page .brand {
  font-size: 1.3rem; /* Increase brand size off the map */
}
.links {
  display: flex;
  gap: 1.6rem;
  transition: transform 0.4s cubic-bezier(0.25, 1, 0.5, 1);
}
.app-menu.not-map-page .links {
  transform: translateY(6px);
}
.links a {
  font-size: 0.85rem;
  letter-spacing: 0.15em;
  color: var(--ink);
  opacity: 0.7;
  transition: opacity 0.2s, font-size 0.4s cubic-bezier(0.25, 1, 0.5, 1);
}
.app-menu.not-map-page .links a {
  font-size: 1.05rem; /* Increase link sizes off the map */
}
.links a:hover,
.links a.router-link-exact-active {
  opacity: 1;
  color: var(--pencil);
}
.actions {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  transition: transform 0.4s cubic-bezier(0.25, 1, 0.5, 1);
}
.app-menu.not-map-page .actions {
  transform: translateY(6px);
}
.icon-btn {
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
.icon-btn:hover {
  opacity: 1;
  background: var(--border);
}
.icon-btn.mobile {
  display: none;
}

/* 抽屉 */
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
.drawer-panel a {
  pointer-events: auto;
  padding: 0.9rem 0.4rem;
  font-size: 1rem;
  letter-spacing: 0.1em;
  color: var(--ink);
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
  .brand {
    max-width: calc(100vw - 7.5rem);
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: clamp(0.9rem, 3.9vw, 1.05rem);
    letter-spacing: 0.02em;
  }
  .app-menu.not-map-page .brand {
    font-size: clamp(0.96rem, 4.1vw, 1.16rem);
  }
  .links.desktop {
    display: none;
  }
  .icon-btn.mobile {
    display: inline-flex;
  }
}
</style>
