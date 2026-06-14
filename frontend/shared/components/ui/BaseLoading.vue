<!-- 加载占位 —— 居中 spinner + 可选文字，供列表 loading=true 时填充空白。
     用法：<BaseLoading text="加载中…" />。文案由调用方传入。 -->
<template>
  <div class="base-loading">
    <BaseSpinner :size="size" />
    <p v-if="text" class="base-loading__text">{{ text }}</p>
  </div>
</template>

<script>
import BaseSpinner from "./BaseSpinner.vue";

export default {
  name: "BaseLoading",
  components: { BaseSpinner },
  props: {
    text: { type: String, default: "" },
    size: { type: [Number, String], default: 28 },
  },
};
</script>

<style scoped>
.base-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.8rem;
  margin-top: 3rem;
}
.base-loading__text {
  font-size: 0.9rem;
  opacity: 0.6;
}
</style>
