<template>
  <div class="app-scroll">
    <router-view />
  </div>
</template>

<script>
export default {
  name: "ReviewApp",
  metaInfo: {
    title: "审核控制台 · 社会实践平台",
    htmlAttrs: { lang: "zh-CN" },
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
