<!-- 空状态 —— 统一现有 3 处 `<p class="empty">` 写法（居中、淡化）。
     用法：<BaseEmpty text="暂无项目" />；可选 icon（BaseIcon name）。
     视觉基线来自 ProjectLibrary.vue:77-80。文案由调用方传入。 -->
<template>
  <div class="base-empty">
    <BaseIcon v-if="icon" :name="icon" :size="32" class="base-empty__icon" />
    <p class="base-empty__text">{{ text }}</p>
    <slot />
  </div>
</template>

<script>
import BaseIcon from "./BaseIcon.vue";

export default {
  name: "BaseEmpty",
  components: { BaseIcon },
  props: {
    text: { type: String, required: true },
    icon: { type: String, default: "" },
  },
};
</script>

<style scoped>
.base-empty {
  text-align: center;
  margin-top: 3rem;
  padding: 1.5rem;
  color: var(--ink-secondary);
}
.base-empty__icon {
  margin-bottom: 0.6rem;
  color: var(--pencil);
  opacity: 0.78;
}
.base-empty__text {
  font-size: 0.95rem;
  color: var(--ink-secondary);
}
</style>
