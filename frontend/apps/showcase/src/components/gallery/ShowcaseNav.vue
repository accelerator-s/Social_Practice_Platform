<!-- showcase 顶部导航 —— 在「组件画廊」与「场景预演」两页之间切换，并提供主题亮暗切换。
     仅本地 dev。 -->
<template>
  <nav class="snav">
    <div class="snav__links">
      <router-link class="snav__link" :to="{ name: $routes.showcase.home }">组件画廊</router-link>
      <router-link class="snav__link" :to="{ name: $routes.showcase.scenarios }">场景预演</router-link>
    </div>
    <div class="snav__actions">
      <span class="snav__vw">视口 {{ width }}px</span>
      <BaseButton variant="icon" :aria-label="theme === 'dark' ? '切到亮色' : '切到暗色'" @click="onToggle">
        <BaseIcon :name="theme === 'dark' ? 'sun' : 'moon'" :size="20" />
      </BaseButton>
    </div>
  </nav>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import { getTheme, toggleTheme, onThemeChange } from "@shared/theme.js";

export default {
  name: "ShowcaseNav",
  components: { BaseButton, BaseIcon },
  data() {
    return { theme: getTheme(), width: 0 };
  },
  created() {
    this._unsub = onThemeChange((t) => {
      this.theme = t;
    });
  },
  mounted() {
    this.onResize();
    window.addEventListener("resize", this.onResize);
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.onResize);
    if (this._unsub) this._unsub();
  },
  methods: {
    onToggle() {
      toggleTheme();
    },
    onResize() {
      this.width = window.innerWidth;
    },
  },
};
</script>

<style scoped>
.snav {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.9rem 1.4rem;
  margin-bottom: 2.4rem;
  background: color-mix(in srgb, var(--surface) 80%, transparent);
  border: 1px solid var(--border);
  border-radius: 8px;
  box-shadow: 0 0.7rem 1.8rem color-mix(in srgb, var(--shadow) 55%, transparent);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
}
.snav__links {
  display: flex;
  gap: 1.2rem;
}
.snav__link {
  font-size: 0.86rem;
  letter-spacing: 0.05em;
  color: var(--ink);
  opacity: 0.7;
  padding: 0.2rem 0;
  border-bottom: 2px solid transparent;
}
.snav__link:hover {
  opacity: 1;
  color: var(--pencil);
}
.snav__link.router-link-exact-active {
  opacity: 1;
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.snav__actions {
  display: flex;
  align-items: center;
  gap: 0.8rem;
}
.snav__vw {
  font-size: 0.8rem;
  opacity: 0.6;
}
</style>
