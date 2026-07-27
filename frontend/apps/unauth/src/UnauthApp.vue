<template>
  <main class="unauth-app">
    <router-view />
  </main>
</template>

<script>
export default {
  name: "UnauthApp",
  metaInfo() {
    return {
      title: this.$t("auth.app.title"),
      htmlAttrs: { lang: "zh-CN" },
    };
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
  background: var(--paper);
}
:root[data-theme="dark"] .unauth-app {
  --on-accent: var(--ink);
}
</style>
