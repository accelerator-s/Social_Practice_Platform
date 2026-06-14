<!-- 网格区 —— BaseGrid auto-fill 响应式排布，缩放窗口可见列数变化。 -->
<template>
  <GallerySection
    caption="Grid"
    desc="auto-fill 响应式网格：缩放窗口宽度，列数自动增减。每格为一张 BaseCard。"
  >
    <div class="grid-wrap">
      <BaseGrid min="12rem" gap="1rem">
        <BaseCard v-for="n in 6" :key="n" class="cell" pad="md">
          <span class="cell__n">{{ n }}</span>
          <span class="cell__t">网格项</span>
        </BaseCard>
      </BaseGrid>
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";

export default {
  name: "GridSection",
  components: { GallerySection, BaseGrid, BaseCard },
};
</script>

<style scoped>
.grid-wrap {
  width: 100%;
}
.cell {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
  align-items: center;
}
.cell__n {
  font-family: "ShipleyRegular", serif;
  font-size: 1.6rem;
  color: var(--pencil);
}
.cell__t {
  font-size: 0.8rem;
  opacity: 0.7;
}
</style>
