<!-- 按钮区 —— 罗列 BaseButton 的全部变体 × 状态。演示用，文案写死。 -->
<template>
  <GallerySection
    caption="Buttons"
    desc="四种变体（实心 / 轮廓 / 胶囊 / 图标）× 尺寸 × 正常 / 禁用 / 加载状态。"
  >
    <div class="row">
      <BaseButton variant="solid">实心</BaseButton>
      <BaseButton variant="outline">轮廓</BaseButton>
      <BaseButton variant="pill">胶囊 CTA</BaseButton>
      <BaseButton variant="icon" aria-label="菜单">
        <BaseIcon name="menu" :size="20" />
      </BaseButton>
    </div>

    <div class="row">
      <BaseButton variant="solid" size="sm">实心 sm</BaseButton>
      <BaseButton variant="outline" size="sm">轮廓 sm</BaseButton>
    </div>

    <div class="row">
      <BaseButton variant="solid" disabled>禁用</BaseButton>
      <BaseButton variant="outline" disabled>禁用</BaseButton>
      <BaseButton variant="solid" loading>加载中</BaseButton>
      <BaseButton variant="outline" loading>加载中</BaseButton>
    </div>

    <div class="row">
      <BaseButton variant="solid" block>整宽块按钮 block</BaseButton>
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";

export default {
  name: "ButtonsSection",
  components: { GallerySection, BaseButton, BaseIcon },
};
</script>

<style scoped>
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.9rem;
  align-items: center;
  width: 100%;
}
</style>
