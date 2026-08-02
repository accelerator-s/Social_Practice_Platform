<template>
  <div
    class="auth-page"
    :class="{
      'auth-page--compact': compact,
      'auth-page--center-panel': centerPanel,
    }"
  >
    <header class="auth-topbar">
      <div class="auth-topbar__brand">
        <img :src="logoUrl" alt="" />
        <span>{{ $t("common.brand") }}</span>
      </div>
      <div class="auth-topbar__actions">
        <LanguageToggle />
        <button
          class="auth-topbar__theme"
          type="button"
          :aria-label="isDark ? $t('common.theme.toLight') : $t('common.theme.toDark')"
          @click="onToggleTheme"
        >
          <BaseIcon :name="isDark ? 'sun' : 'moon'" :size="20" />
        </button>
      </div>
    </header>

    <main class="auth-page__main">
      <AuthHero
        :title="hero.title"
        :subtitle="hero.subtitle"
        :features="hero.features"
        :tags="hero.tags"
      />

      <section class="auth-panel" :aria-label="panelAria">
        <slot />
        <slot name="quote" />
      </section>
    </main>
  </div>
</template>

<script>
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import LanguageToggle from "@shared/components/ui/LanguageToggle.vue";
import { getTheme, toggleTheme, onThemeChange } from "@shared/theme.js";
import AuthHero from "./AuthHero.vue";

export default {
  name: "AuthShell",
  components: { BaseIcon, LanguageToggle, AuthHero },
  props: {
    hero: { type: Object, required: true },
    panelAria: { type: String, required: true },
    compact: { type: Boolean, default: false },
    centerPanel: { type: Boolean, default: false },
  },
  data() {
    return {
      isDark: getTheme() === "dark",
      logoUrl: `${import.meta.env.BASE_URL}logo.svg`,
    };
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
  },
};
</script>

<!-- 卡片与表单控件样式被插槽内容使用，走全局样式模块 -->
<style src="./auth-card.css"></style>

<style scoped>
.auth-page {
  /* 整页统一底色，插画靠渐隐融入，不再分成左右两块面板 */
  --login-bg: #f7f9f8;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  background: var(--login-bg);
}
:root[data-theme="dark"] .auth-page {
  /* 暗色不是滤镜压暗，单独一组配色 */
  --login-bg: #101417;
  --ink: #eef3f0;
  --ink-secondary: #98a59f;
  --border: #30383d;
}
.auth-topbar {
  position: relative;
  z-index: 2;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: clamp(4.5rem, 12.4vh, 7rem);
  padding: 0 clamp(1.5rem, 3.1vw, 3.75rem);
}
.auth-topbar__brand {
  display: inline-flex;
  align-items: center;
  gap: 0.65rem;
  font-size: clamp(1.05rem, 1.8vw, 1.6rem);
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--ink);
}
.auth-topbar__brand img {
  width: clamp(2.1rem, 2.9vw, 2.75rem);
  height: clamp(2.1rem, 2.9vw, 2.75rem);
}
.auth-topbar__actions {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.auth-topbar__theme {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--ink);
  opacity: 0.8;
  transition: opacity 0.2s, background 0.2s, transform 0.18s ease;
}
.auth-topbar__theme:hover {
  opacity: 1;
  background: var(--accent-soft);
  transform: rotate(8deg) scale(1.05);
}
.auth-topbar__theme:active {
  transform: rotate(0) scale(0.94);
}
.auth-page__main {
  position: relative;
  flex: 1 1 auto;
  min-height: 0;
  overflow: hidden;
  display: grid;
  /* 栏宽按视宽百分比取值，外侧 1fr 弹性留白；hero 栏压过中轴线，
     卡片栏收窄并整体让到 50vw 插画右侧，避免盖住山水 */
  grid-template-columns:
    minmax(0, 1fr) minmax(0, 52vw) minmax(0, 38vw) minmax(0, 1fr);
  grid-template-rows: minmax(0, 1fr);
}
.auth-hero {
  grid-column: 2;
}
.auth-panel {
  position: relative;
  z-index: 1;
  grid-column: 3;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-gutter: stable;
  scrollbar-color: transparent transparent;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: flex-start;
  gap: clamp(1rem, 3vh, 2.1rem);
  /* 顶边距与左侧 hero 取同一值，卡片顶边和标题齐平 */
  padding: clamp(1.25rem, 4.7vh, 3.5rem) clamp(1.25rem, 3vw, 3rem)
    clamp(1.25rem, 4vh, 3rem) clamp(1.25rem, 3vw, 3rem);
}
.auth-panel::-webkit-scrollbar-thumb,
.auth-panel::-webkit-scrollbar-thumb:hover {
  border-color: transparent;
  background: transparent;
}
.auth-page--compact .auth-panel {
  padding-top: clamp(1.25rem, 4.4vh, 3.25rem);
  padding-bottom: 0;
}

@media (max-height: 52rem) {
  .auth-page--compact .auth-panel {
    padding-top: clamp(0.75rem, 2.5vh, 1.25rem);
  }
}

@media (max-width: 60rem) and (max-height: 52rem) {
  .auth-page--compact .auth-panel {
    padding-top: 0;
  }
}

@media (min-width: 60.001rem) {
  .auth-page--center-panel .auth-panel {
    justify-content: center;
    justify-content: safe center;
    padding-top: clamp(1.25rem, 4vh, 3rem);
    /* 下方多留少量空间，让找回密码卡片在视觉中心上方一点 */
    padding-bottom: clamp(7.25rem, 17vh, 11rem);
  }
}

@media (max-width: 60rem) {
  .auth-page__main {
    grid-template-columns: 1fr;
  }
  /* 窄屏不放山水图和欢迎区，只留居中卡片 + 底部标语 */
  .auth-hero {
    display: none;
  }
  .auth-panel {
    grid-column: 1;
    align-items: center;
    padding-top: 1.5rem;
  }
}
@media (max-width: 48rem) {
  .auth-topbar {
    padding: 0 1.1rem;
  }
  .auth-topbar__brand {
    max-width: calc(100vw - 8rem);
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: clamp(0.9rem, 3.9vw, 1.05rem);
    letter-spacing: 0.02em;
  }
  .auth-panel {
    padding: 1rem 1.1rem 2.5rem;
  }
}
</style>
