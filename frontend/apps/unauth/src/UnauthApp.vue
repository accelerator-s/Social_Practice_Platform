<template>
  <main class="unauth-app smart-scrollbar">
    <router-view />
  </main>
</template>

<script>
import smartScrollbarMixin from "@shared/components/behaviors/smartScrollbarMixin.js";

export default {
  name: "UnauthApp",
  mixins: [smartScrollbarMixin],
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
