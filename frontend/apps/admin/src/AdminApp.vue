<template>
  <div class="app-scroll">
    <router-view />
  </div>
</template>

<script>
export default {
  name: "AdminApp",
  metaInfo() {
    return {
      title: this.$t("admin.app.title"),
      htmlAttrs: { lang: "zh-CN" },
    };
  },
};
</script>

<style scoped>
.app-scroll {
  position: fixed;
  inset: 0;
  overflow-y: auto;
}
</style>
