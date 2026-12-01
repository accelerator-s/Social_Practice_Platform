<template>
  <BaseCard
    as="router-link"
    interactive
    class="result-gallery-card"
    :to="$loc({ name: $routes.portal.results.detail, params: { resultId: result.id } })"
  >
    <div class="thumb">
      <ContentImage v-if="safeThumbnail" class="thumb-media" :src="safeThumbnail" :alt="result.title" />
      <div v-else class="thumb-summary">
        <BaseIcon class="thumb-symbol" :name="typeIcon" :size="30" />
        <p>{{ summary }}</p>
      </div>

      <BaseTag variant="solid" class="type">{{ typeLabel }}</BaseTag>
    </div>
    <div class="meta">
      <h4 class="title">{{ result.title }}</h4>
      <p v-if="result.category" class="date">{{ result.category.name }}</p>
      <time class="date">{{ result.date }}</time>
    </div>
  </BaseCard>
</template>

<script>
import { safeOutcomeUrl, outcomeSummary, OUTCOME_TYPE_ICONS } from "@shared/data/outcome-media.js";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import ContentImage from "@shared/components/ui/ContentImage.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";

const TYPE_KEYS = {
  image: "portal.resultGalleryCard.typeImage",
  video: "portal.resultGalleryCard.typeVideo",
  article: "portal.resultGalleryCard.typeArticle",
};

export default {
  name: "ResultGalleryCard",
  components: { BaseCard, BaseIcon, BaseTag, ContentImage },
  props: { result: { type: Object, required: true } },
  computed: {
    safeThumbnail() { return safeOutcomeUrl(this.result.thumbnail); },
    summary() { return outcomeSummary(this.result); },
    typeIcon() { return OUTCOME_TYPE_ICONS[this.result.type] || "article"; },
    typeLabel() {
      if (["text", "link", "article"].includes(this.result.type)) return this.$t(`outcome.${this.result.type}`);
      const key = TYPE_KEYS[this.result.type];
      return key ? this.$t(key) : this.$t("portal.resultGalleryCard.typeDefault");
    },
  },
};
</script>

<style scoped>
/* 无封面时用类型图标加摘要占位，标题只在下方 meta 出现一次。 */
.thumb-summary { position: absolute; inset: 0; padding: 2.8rem 1.1rem 1rem; display: flex; flex-direction: column; gap: .7rem; overflow: hidden; background: var(--accent-soft); color: var(--ink); }
.thumb-summary p { display: -webkit-box; -webkit-line-clamp: 4; -webkit-box-orient: vertical; overflow: hidden; font-size: .82rem; line-height: 1.65; color: var(--ink-secondary); }
.thumb-symbol { color: var(--pencil); }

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
.thumb-media {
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
