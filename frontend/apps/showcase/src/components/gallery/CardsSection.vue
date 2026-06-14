<!-- 卡片区 —— BaseCard 的静态 / 可交互（hover 上浮）/ 内边距档位演示。 -->
<template>
  <GallerySection
    caption="Cards"
    desc="卡片外壳：静态、可交互（hover 上浮）、不同内边距档位。视觉与现有项目/成果卡一致。"
  >
    <BaseCard class="demo-card" pad="md">
      <h4 class="demo-card__title">静态卡片</h4>
      <p class="demo-card__text">默认 div 容器，4px 圆角 + 纸面玻璃质感。</p>
    </BaseCard>

    <BaseCard class="demo-card" interactive pad="md">
      <h4 class="demo-card__title">可交互卡片</h4>
      <p class="demo-card__text">悬停时轻微上浮并加深投影（hover 试试）。</p>
    </BaseCard>

    <BaseCard class="demo-card" pad="lg">
      <h4 class="demo-card__title">大内边距 lg</h4>
      <p class="demo-card__text">pad="lg" 适合内容详情卡。</p>
    </BaseCard>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";

export default {
  name: "CardsSection",
  components: { GallerySection, BaseCard },
};
</script>

<style scoped>
.demo-card {
  width: 16rem;
}
.demo-card__title {
  font-size: 1.05rem;
  margin-bottom: 0.5rem;
}
.demo-card__text {
  font-size: 0.88rem;
  line-height: 1.6;
  opacity: 0.8;
}
</style>
