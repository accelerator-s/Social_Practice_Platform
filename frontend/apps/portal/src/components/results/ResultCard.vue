<template>
  <BaseCard
    as="router-link"
    interactive
    class="result-card"
    :to="$loc({ name: $routes.portal.results.detail, params: { resultId: result.id } })"
  >
    <div class="thumb">
      <ContentImage class="thumb-media" :src="result.thumbnail" :alt="result.title" />
      <BaseTag variant="solid" class="type">{{ typeLabel }}</BaseTag>
    </div>
    <div class="meta">
      <h4 class="title">{{ result.title }}</h4>
      <time class="date">{{ result.date }}</time>
    </div>
  </BaseCard>
</template>

<script>
import ContentImage from "@shared/components/ui/ContentImage.vue";
// 成果库卡片。type: image|video|article。
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";

const TYPE_KEYS = {
  image: "portal.resultCard.typeImage",
  video: "portal.resultCard.typeVideo",
  article: "portal.resultCard.typeArticle",
};

export default {
  name: "ResultCard",
  components: { BaseCard, BaseTag, ContentImage },
  props: { result: { type: Object, required: true } },
  computed: {
    typeLabel() {
      const key = TYPE_KEYS[this.result.type];
      return key ? this.$t(key) : this.$t("portal.resultCard.typeDefault");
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
.thumb-media { position: absolute; inset: 0; width: 100%; height: 100%; }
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
