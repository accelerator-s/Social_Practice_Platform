<template>
  <main class="unauth-app">
    <router-view />
  </main>
</template>

<script>
export default {
  name: "UnauthApp",
  metaInfo: {
    title: "登录 · 社会实践平台",
    htmlAttrs: { lang: "zh-CN" },
  },
};
</script>

<style scoped>
.unauth-app {
  position: fixed;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow-y: auto;
  background:
    radial-gradient(circle at 16% 20%, color-mix(in srgb, var(--pencil) 8%, transparent), transparent 30%),
    linear-gradient(180deg, var(--paper), color-mix(in srgb, var(--surface) 84%, var(--paper)));
}
</style>
