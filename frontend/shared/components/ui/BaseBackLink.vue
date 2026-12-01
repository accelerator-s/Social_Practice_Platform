<!-- 返回链接：箭头图标 + 文本，统一替代各详情页手写的 .back。
     用法：<BaseBackLink :to="$loc({ name: $routes.xxx })">{{ $t('...') }}</BaseBackLink>
     不传 to 时渲染按钮并透传 click（跨应用跳转等场景）。 -->
<template>
  <router-link v-if="to" class="base-back-link" :to="to">
    <BaseIcon name="arrow-left" :size="18" />
    <span><slot /></span>
  </router-link>
  <button v-else class="base-back-link" type="button" @click="$emit('click')">
    <BaseIcon name="arrow-left" :size="18" />
    <span><slot /></span>
  </button>
</template>

<script>
import BaseIcon from "./BaseIcon.vue";

export default {
  name: "BaseBackLink",
  components: { BaseIcon },
  props: {
    to: { type: [String, Object], default: null },
  },
};
</script>

<style scoped>
.base-back-link {
  /* 独占一行但点击区不拉满，避免与后续 inline 元素（如 HeadingSeparator）同行。 */
  display: flex;
  width: fit-content;
  max-width: 100%;
  align-items: center;
  gap: 0.35rem;
  margin: 0 0 var(--page-heading-gap);
  padding: 0;
  border: 0;
  background: none;
  font: inherit;
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--pencil);
  text-decoration: none;
  cursor: pointer;
  transition: color 0.18s ease, transform 0.18s ease;
}
.base-back-link:hover {
  color: color-mix(in srgb, var(--pencil) 78%, var(--ink));
  transform: translateX(-0.2rem);
}
.base-back-link span {
  text-decoration: underline;
  text-decoration-color: transparent;
  text-underline-offset: 0.22em;
  transition: text-decoration-color 0.18s ease;
}
.base-back-link:hover span {
  text-decoration-color: currentColor;
}
</style>
