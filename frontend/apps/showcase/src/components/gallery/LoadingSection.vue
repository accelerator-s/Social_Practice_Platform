<!-- 加载区 —— BaseSpinner 与 BaseLoading（含文字 / 不同尺寸）。 -->
<template>
  <GallerySection
    caption="Loading"
    desc="纯 CSS 旋转环。BaseSpinner 单独使用，或 BaseLoading 居中带文字占位。"
  >
    <BaseCard class="frame" pad="lg">
      <BaseSpinner :size="22" />
    </BaseCard>
    <BaseCard class="frame" pad="lg">
      <BaseLoading text="加载中…" />
    </BaseCard>
    <BaseCard class="frame" pad="lg">
      <BaseLoading :size="40" text="较大尺寸" />
    </BaseCard>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseSpinner from "@shared/components/ui/BaseSpinner.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "LoadingSection",
  components: { GallerySection, BaseCard, BaseSpinner, BaseLoading },
};
</script>

<style scoped>
.frame {
  width: 14rem;
  min-height: 8rem;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
