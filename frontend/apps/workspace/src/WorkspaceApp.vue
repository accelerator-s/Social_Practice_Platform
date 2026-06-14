<template>
  <div class="app-scroll">
    <router-view />
  </div>
</template>

<script>
export default {
  name: "WorkspaceApp",
  metaInfo: {
    title: "项目工作台 · 社会实践平台",
    htmlAttrs: { lang: "zh-CN" },
  },
};
</script>

<style scoped>
/* 全局 body 为 overflow:hidden，各非 portal 应用自带可滚动容器。 */
.app-scroll {
  position: fixed;
  inset: 0;
  overflow-y: auto;
}
</style>
