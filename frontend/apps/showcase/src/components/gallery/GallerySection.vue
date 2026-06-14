<!-- 画廊分区外壳 —— 统一的标题分隔 + 内容容器，供各 *Section 复用。
     仅本地 showcase 使用。caption 为分区标签，desc 为可选说明。 -->
<template>
  <section class="gallery-section">
    <header class="gallery-section__head">
      <HeadingSeparator :caption="caption" />
      <p v-if="desc" class="gallery-section__desc">{{ desc }}</p>
    </header>
    <div class="gallery-section__body">
      <slot />
    </div>
  </section>
</template>

<script>
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";

export default {
  name: "GallerySection",
  components: { HeadingSeparator },
  props: {
    caption: { type: String, required: true },
    desc: { type: String, default: "" },
  },
};
</script>

<style scoped>
.gallery-section {
  margin-bottom: 3.6rem;
}
.gallery-section__head {
  margin-bottom: 1.4rem;
}
.gallery-section__desc {
  margin-top: 0.6rem;
  font-size: 0.88rem;
  opacity: 0.7;
  max-width: 44rem;
}
.gallery-section__body {
  display: flex;
  flex-wrap: wrap;
  gap: 1.4rem;
  align-items: flex-start;
}
</style>
