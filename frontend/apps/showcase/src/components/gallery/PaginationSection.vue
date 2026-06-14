<!-- 分页区 —— BasePagination 受控演示，page 由本地 state 持有。 -->
<template>
  <GallerySection
    caption="Pagination"
    desc="纯展示分页器，由调用方持有当前页。少页全展开，多页用 … 折叠中间段。"
  >
    <div class="block">
      <p class="caption">5 页（全展开）·当前第 {{ pageA }} 页</p>
      <BasePagination
        :page="pageA"
        :total="50"
        :page-size="10"
        @change="pageA = $event"
      />
    </div>

    <div class="block">
      <p class="caption">20 页（折叠）·当前第 {{ pageB }} 页</p>
      <BasePagination
        :page="pageB"
        :total="200"
        :page-size="10"
        @change="pageB = $event"
      />
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BasePagination from "@shared/components/ui/BasePagination.vue";

export default {
  name: "PaginationSection",
  components: { GallerySection, BasePagination },
  data() {
    return { pageA: 1, pageB: 8 };
  },
};
</script>

<style scoped>
.block {
  width: 100%;
}
.caption {
  font-size: 0.85rem;
  opacity: 0.7;
}
</style>
