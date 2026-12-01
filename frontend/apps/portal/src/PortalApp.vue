<template>
  <AppShell />
</template>

<script>
import AppShell from "@shared/components/application-shell/AppShell.vue";

export default {
  name: "PortalApp",
  components: { AppShell },
  metaInfo() {
    return {
      title: this.$t("portal.app.title"),
      htmlAttrs: { lang: "zh-CN" },
    };
  },
};
</script>
