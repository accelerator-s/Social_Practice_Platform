<template>
  <BaseCard
    as="a"
    interactive
    class="result-card"
    :href="result.url"
    target="_blank"
    rel="noopener"
  >
    <div class="thumb" :style="thumbStyle">
      <BaseTag variant="solid" class="type">{{ typeLabel }}</BaseTag>
    </div>
    <div class="meta">
      <h4 class="title">{{ result.title }}</h4>
      <time class="date">{{ result.date }}</time>
    </div>
  </BaseCard>
</template>

<script>
// 成果库卡片。type: image|video|article。
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";

const TYPE_LABELS = { image: "图片", video: "视频", article: "文章" };

export default {
  name: "ResultCard",
  components: { BaseCard, BaseTag },
  props: { result: { type: Object, required: true } },
  computed: {
    typeLabel() {
      return TYPE_LABELS[this.result.type] || "成果";
    },
    thumbStyle() {
      return this.result.thumbnail
        ? { backgroundImage: `url(${this.result.thumbnail})` }
        : {};
    },
  },
};
</script>

<style scoped>
.result-card {
  display: flex;
  flex-direction: column;
}
.thumb {
  position: relative;
  padding-top: 66%;
  background-color: var(--placeholder);
  background-size: cover;
  background-position: center;
}
.type {
  position: absolute;
  top: 0.6rem;
  left: 0.6rem;
}
.meta {
  padding: 0.9rem;
}
.title {
  font-size: 1rem;
  margin-bottom: 0.3rem;
}
.date {
  font-size: 0.75rem;
  opacity: 0.55;
}
</style>
