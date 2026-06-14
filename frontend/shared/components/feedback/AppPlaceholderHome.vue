<template>
  <main class="placeholder-home">
    <PaperBackdrop />
    <section class="placeholder-card">
      <p class="eyebrow">{{ eyebrow }}</p>
      <h1 class="title">{{ title }}</h1>
      <p class="subtitle">{{ subtitle }}</p>
      <ul class="todo">
        <li v-for="(item, i) in items" :key="i">{{ item }}</li>
      </ul>
      <p class="note">{{ note }}</p>
    </section>
  </main>
</template>

<script>
// 应用占位首页 —— P1 阶段用于证明 workspace / review / showcase 可独立启动、
// 共享纸面视觉、且不依赖 Three.js。真实页面在后续各期填充。
import PaperBackdrop from "./PaperBackdrop.vue";

export default {
  name: "AppPlaceholderHome",
  components: { PaperBackdrop },
  props: {
    eyebrow: { type: String, default: "" },
    title: { type: String, required: true },
    subtitle: { type: String, default: "" },
    items: { type: Array, default: () => [] },
    note: { type: String, default: "" },
  },
};
</script>

<style scoped>
.placeholder-home {
  position: relative;
  z-index: 1;
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 6rem 1.5rem;
}
.placeholder-card {
  position: relative;
  z-index: 1;
  max-width: 36rem;
  width: 100%;
  background: color-mix(in srgb, var(--surface) 86%, transparent);
  border: 1px solid var(--border);
  border-radius: 14px;
  box-shadow: 0 16px 48px var(--shadow);
  padding: 2.4rem 2.2rem;
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}
.eyebrow {
  font-family: "ShipleyRegular", serif;
  letter-spacing: 0.22em;
  font-size: 0.72rem;
  text-transform: uppercase;
  color: var(--pencil);
  opacity: 0.85;
  margin-bottom: 0.8rem;
}
.title {
  font-family: "DunHuangFeiTianXingKai", "SabonLTStd", serif;
  font-size: 2rem;
  color: var(--ink);
  margin-bottom: 0.6rem;
}
.subtitle {
  color: var(--ink);
  opacity: 0.78;
  line-height: 1.7;
  margin-bottom: 1.4rem;
}
.todo {
  list-style: none;
  display: grid;
  gap: 0.5rem;
  margin-bottom: 1.4rem;
}
.todo li {
  position: relative;
  padding-left: 1.2rem;
  color: var(--ink);
  opacity: 0.9;
  line-height: 1.5;
}
.todo li::before {
  content: "";
  position: absolute;
  left: 0;
  top: 0.55em;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--pencil);
  opacity: 0.7;
}
.note {
  font-size: 0.82rem;
  color: var(--ink);
  opacity: 0.55;
  border-top: 1px dashed var(--border);
  padding-top: 1rem;
  line-height: 1.6;
}
@media (max-width: 48rem) {
  .placeholder-card {
    padding: 1.8rem 1.4rem;
  }
  .title {
    font-size: 1.6rem;
  }
}
</style>
