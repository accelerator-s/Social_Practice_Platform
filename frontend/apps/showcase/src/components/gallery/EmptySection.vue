<!-- 空状态区 —— BaseEmpty 纯文字 / 带图标两种。 -->
<template>
  <GallerySection
    caption="Empty"
    desc="空状态占位：纯文字，或附一个图标。用于列表无数据时。"
  >
    <BaseCard class="frame" pad="lg">
      <BaseEmpty text="还没有任何项目" />
    </BaseCard>
    <BaseCard class="frame" pad="lg">
      <BaseEmpty icon="clipboard" text="暂无报名活动" />
    </BaseCard>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";

export default {
  name: "EmptySection",
  components: { GallerySection, BaseCard, BaseEmpty },
};
</script>

<style scoped>
.frame {
  width: 18rem;
  min-height: 9rem;
}
</style>
