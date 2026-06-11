<template>
  <AppShell />
</template>

<script>
import AppShell from "./components/application-shell/AppShell.vue";

export default {
  name: "App",
  components: { AppShell },
  metaInfo: {
    title: "交我实践·知行山海",
    htmlAttrs: { lang: "zh-CN" },
  },
};
</script>
