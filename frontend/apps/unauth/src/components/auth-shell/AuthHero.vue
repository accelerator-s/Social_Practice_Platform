<template>
  <aside class="auth-hero">
    <div class="auth-hero__bg" aria-hidden="true">
      <div class="auth-hero__img" :style="bgStyle"></div>
      <div class="auth-hero__veil"></div>
    </div>

    <div class="auth-hero__content">
      <h1 class="auth-hero__title">{{ title }}</h1>
      <p class="auth-hero__subtitle">{{ subtitle }}</p>

      <ul v-if="tags.length" class="auth-hero__tags">
        <li v-for="tag in tags" :key="tag">{{ tag }}</li>
      </ul>

      <ul class="auth-hero__features">
        <li v-for="feature in features" :key="feature.title">
          <svg class="auth-hero__icon" viewBox="0 0 24 24" aria-hidden="true">
            <path v-for="d in icons[feature.icon]" :key="d" :d="d" />
          </svg>
          <div>
            <h3>{{ feature.title }}</h3>
            <p>{{ feature.text }}</p>
          </div>
        </li>
      </ul>
    </div>
  </aside>
</template>

<script>
// 图标由页面在 feature.icon 里按名称指定
const ICONS = {
  map: ["M9 4.5 3.5 6.5v13L9 17.5l6 2 5.5-2v-13l-5.5 2-6-2Z", "M9 4.5v13", "M15 6.5v13"],
  clipboard: [
    "M9 5H6.5A1.5 1.5 0 0 0 5 6.5v13A1.5 1.5 0 0 0 6.5 21h11a1.5 1.5 0 0 0 1.5-1.5v-13A1.5 1.5 0 0 0 17.5 5H15",
    "M9 3h6v4H9z",
    "m8.5 14 2.2 2.2 4.8-5",
  ],
  partners: [
    "M9.5 11a3.4 3.4 0 1 0 0-6.8 3.4 3.4 0 0 0 0 6.8Z",
    "M3.5 20a6 6 0 0 1 12 0",
    "M15.5 4.6a3.4 3.4 0 0 1 0 6",
    "M17.6 14.5a6 6 0 0 1 3 5.5",
  ],
  mail: ["M3.5 6h17v12h-17z", "M3.5 7l8.5 6 8.5-6"],
  shield: [
    "M12 3l7 3v5c0 4.4-2.9 7.4-7 9-4.1-1.6-7-4.6-7-9V6l7-3Z",
    "M9 11.6l2.1 2.1 4-4.2",
  ],
  key: [
    "M8.5 12a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7Z",
    "M11 13.5 19 5.5",
    "M15.8 8.7l2.4 2.4",
    "M13.2 11.3l1.7 1.7",
  ],
};

export default {
  name: "AuthHero",
  props: {
    title: { type: String, required: true },
    subtitle: { type: String, required: true },
    features: { type: Array, required: true },
    tags: { type: Array, default: () => [] },
  },
  computed: {
    icons() {
      return ICONS;
    },
    bgStyle() {
      return {
        "--auth-hero-light-image": `url(${import.meta.env.BASE_URL}img/auth-background-light.png)`,
        "--auth-hero-dark-image": `url(${import.meta.env.BASE_URL}img/auth-background-dark.png)`,
      };
    },
  },
};
</script>

<style scoped>
.auth-hero {
  min-height: 100%;
}
.auth-hero__bg {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}
.auth-hero__img {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  width: 50vw;
  background-image: var(--auth-hero-light-image);
  background-repeat: no-repeat;
  background-size: cover;
  background-position: left center;
}
.auth-hero__veil {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  width: 50vw;
  background:
    linear-gradient(90deg, transparent 64%, var(--login-bg) 100%),
    linear-gradient(
      180deg,
      rgba(247, 249, 248, 0.66) 0%,
      rgba(247, 249, 248, 0.32) 46%,
      rgba(247, 249, 248, 0) 78%
    );
}
:root[data-theme="dark"] .auth-hero__img {
  background-image: var(--auth-hero-dark-image);
}
:root[data-theme="dark"] .auth-hero__veil {
  background:
    linear-gradient(90deg, transparent 64%, var(--login-bg) 100%),
    linear-gradient(
      180deg,
      rgba(10, 15, 17, 0.74) 0%,
      rgba(10, 15, 17, 0.38) 40%,
      rgba(10, 15, 17, 0.24) 70%,
      rgba(10, 15, 17, 0.34) 100%
    );
}
.auth-hero__content {
  position: relative;
  z-index: 1;
  padding: clamp(1.25rem, 4.7vh, 3.5rem) clamp(1rem, 2vw, 2.5rem) 2rem
    clamp(1rem, 1.2vw, 1.5rem);
}
.auth-hero__title {
  font-size: clamp(2rem, 3.4vw, 3.25rem);
  font-weight: 700;
  line-height: 1.15;
  color: var(--ink);
}
.auth-hero__subtitle {
  margin-top: clamp(0.6rem, 1.6vh, 1.1rem);
  font-size: clamp(1rem, 1.3vw, 1.3rem);
  line-height: 1.7;
  color: var(--ink-secondary);
}
/* 标签胶囊走半透明底 + 描边，压在插画上也只是轻纱一层，不挡山水 */
.auth-hero__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem clamp(0.6rem, 1vw, 1rem);
  margin-top: clamp(0.9rem, 2.2vh, 1.6rem);
  list-style: none;
}
.auth-hero__tags li {
  padding: 0.3rem 0.9rem;
  border: 1px solid var(--border);
  border-radius: 999px;
  font-size: clamp(0.8rem, 0.95vw, 1rem);
  color: var(--ink);
  background: rgba(255, 255, 255, 0.45);
}
:root[data-theme="dark"] .auth-hero__tags li {
  color: var(--ink-secondary);
  background: rgba(16, 20, 23, 0.42);
}
/* hero 栏加宽后特性改两列铺开，撑起越过中轴线的版面 */
.auth-hero__features {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(1rem, 3vh, 2.1rem) clamp(1.25rem, 2.2vw, 2.5rem);
  margin-top: clamp(1.4rem, 3.4vh, 2.6rem);
  list-style: none;
}
/* 恰好 3 条时首条跨整行作主推，其余两条并排，避免 2+1 缺角 */
.auth-hero__features li:first-child:nth-last-child(3) {
  grid-column: 1 / -1;
}
.auth-hero__features li {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 1.1rem;
  align-items: start;
}
/* 图标可能落在水墨深绿区上，沿描边加一圈纸色光晕衬出来，不引入任何色块 */
.auth-hero__icon {
  width: clamp(1.7rem, 2.6vw, 2.6rem);
  height: clamp(1.7rem, 2.6vw, 2.6rem);
  margin-top: 0.15rem;
  color: var(--pencil);
  filter: drop-shadow(0 0 1px var(--paper)) drop-shadow(0 0 2px var(--paper))
    drop-shadow(0 0 5px var(--paper));
}
.auth-hero__icon path {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.auth-hero__features h3 {
  font-size: clamp(1rem, 1.3vw, 1.3rem);
  font-weight: 700;
  color: var(--ink);
}
.auth-hero__features p {
  margin-top: 0.35rem;
  font-size: clamp(0.85rem, 1.05vw, 1.05rem);
  line-height: 1.6;
  color: var(--ink-secondary);
}
</style>
