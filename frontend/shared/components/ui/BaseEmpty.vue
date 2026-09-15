<!-- 空状态的文字由调用方传入，icon 可选。 -->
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
