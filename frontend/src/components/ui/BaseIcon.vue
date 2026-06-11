<template>
  <svg
    class="base-icon"
    :width="size"
    :height="size"
    :viewBox="viewBox"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    aria-hidden="true"
    focusable="false"
  >
    <path
      v-for="(p, i) in paths"
      :key="i"
      :d="p.d"
      :fill="p.fill || 'none'"
      stroke="currentColor"
      stroke-width="1.6"
      stroke-linecap="round"
      stroke-linejoin="round"
    />
  </svg>
</template>

<script>
// 单组件图标 —— 按 name 从 resources/icons 渲染 SVG path，currentColor 随主题变色。
// 用法：<BaseIcon name="sun" :size="22" />
import { ICONS } from "../../resources/icons/index.js";

export default {
  name: "BaseIcon",
  props: {
    name: { type: String, required: true },
    size: { type: [Number, String], default: 24 },
  },
  computed: {
    icon() {
      return ICONS[this.name] || { paths: [], viewBox: "0 0 24 24" };
    },
    paths() {
      return this.icon.paths || [];
    },
    viewBox() {
      return this.icon.viewBox || "0 0 24 24";
    },
  },
};
</script>

<style scoped>
.base-icon {
  display: inline-block;
  vertical-align: middle;
  color: inherit;
}
</style>
