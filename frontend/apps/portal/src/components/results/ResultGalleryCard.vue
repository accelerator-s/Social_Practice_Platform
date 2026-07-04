<!-- 成果库列表卡片 —— 与 ResultCard 同视觉，但点击进入「站内成果详情」路由（而非外链原始资源）。
     供公开成果库列表页（PublicResults）使用，不改动既有 ResultCard 的外链行为。 -->
<template>
  <BaseCard
    as="router-link"
    interactive
    class="result-gallery-card"
    :to="$loc({ name: $routes.portal.results.detail, params: { resultId: result.id } })"
  >
    <div class="thumb">
      <img :src="thumbImage" :alt="$t('portal.resultGalleryCard.coverAlt', { title: result.title })" @error="onThumbError" />
      <BaseTag variant="solid" class="type">{{ typeLabel }}</BaseTag>
    </div>
    <div class="meta">
      <h4 class="title">{{ result.title }}</h4>
      <time class="date">{{ result.date }}</time>
    </div>
  </BaseCard>
</template>

<script>
import { activityPlaceholderImage } from "@shared/data/media.js";
import { getTheme, onThemeChange } from "@shared/theme.js";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";

const TYPE_KEYS = {
  image: "portal.resultGalleryCard.typeImage",
  video: "portal.resultGalleryCard.typeVideo",
  article: "portal.resultGalleryCard.typeArticle",
};

export default {
  name: "ResultGalleryCard",
  components: { BaseCard, BaseTag },
  props: { result: { type: Object, required: true } },
  data() {
    return { thumbFailed: false, theme: getTheme() };
  },
  mounted() {
    this._offTheme = onThemeChange((theme) => {
      this.theme = theme;
    });
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
  },
  computed: {
    typeLabel() {
      const key = TYPE_KEYS[this.result.type];
      return key ? this.$t(key) : this.$t("portal.resultGalleryCard.typeDefault");
    },
    thumbImage() {
      if (this.thumbFailed || !this.result.thumbnail) {
        return activityPlaceholderImage(this.theme);
      }
      return this.result.thumbnail;
    },
  },
  watch: {
    "result.id"() {
      this.thumbFailed = false;
    },
  },
  methods: {
    onThumbError() {
      this.thumbFailed = true;
    },
  },
};
</script>

<style scoped>
.result-gallery-card {
  display: flex;
  flex-direction: column;
}
.thumb {
  position: relative;
  padding-top: 66%;
  background-color: var(--placeholder);
  overflow: hidden;
}
.thumb img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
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
