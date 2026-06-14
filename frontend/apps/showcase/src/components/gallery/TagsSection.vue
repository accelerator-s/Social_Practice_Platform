<!-- 标签区 —— BaseTag 三种变体演示。 -->
<template>
  <GallerySection
    caption="Tags"
    desc="三种变体：surface 分类（可覆盖文字色）、solid 暗底白字角标、chip 胶囊轮廓。"
  >
    <div class="row">
      <BaseTag variant="surface">红色教育</BaseTag>
      <BaseTag variant="surface" color="#b3402e">环境保护</BaseTag>
      <BaseTag variant="surface" color="#2f6f9e">乡村振兴</BaseTag>
    </div>
    <div class="row">
      <BaseTag variant="solid">图片</BaseTag>
      <BaseTag variant="solid">视频</BaseTag>
      <BaseTag variant="solid">文章</BaseTag>
    </div>
    <div class="row">
      <BaseTag variant="chip">招募中</BaseTag>
      <BaseTag variant="chip">已结项</BaseTag>
      <BaseTag variant="chip">待审核</BaseTag>
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";

export default {
  name: "TagsSection",
  components: { GallerySection, BaseTag },
};
</script>

<style scoped>
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.7rem;
  align-items: center;
  width: 100%;
}
</style>
