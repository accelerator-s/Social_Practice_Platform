<!-- 提交前的展示预览：按公开成果库卡片的样子拼出封面、类型、标题与分类，
     让提交人知道审核通过后成果在库里长什么样。 -->
<template>
  <figure class="card-preview">
    <figcaption class="card-preview__caption">{{ $t('outcome.previewCaption') }}</figcaption>
    <div class="card-preview__card">
      <div class="card-preview__thumb">
        <img v-if="thumbnail" class="card-preview__media" :src="thumbnail" alt="" />
        <div v-else class="card-preview__summary">
          <BaseIcon class="card-preview__symbol" :name="icon" :size="30" />
          <p>{{ summary || $t('outcome.previewEmptySummary') }}</p>
        </div>
        <span class="card-preview__type">{{ $t(`outcome.${type}`) }}</span>
      </div>
      <div class="card-preview__meta">
        <strong>{{ title || $t('outcome.previewUntitled') }}</strong>
        <span>{{ categoryName || $t('outcome.uncategorized') }}</span>
      </div>
    </div>
    <p v-if="batchCount > 1" class="card-preview__note">{{ $t('outcome.previewBatch', { n: batchCount }) }}</p>
  </figure>
</template>

<script>
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import { OUTCOME_TYPE_ICONS, outcomeSummary } from "@shared/data/outcome-media.js";

export default {
  name: "OutcomeCardPreview",
  components: { BaseIcon },
  props: {
    type: { type: String, required: true },
    title: { type: String, default: "" },
    description: { type: String, default: "" },
    content: { type: String, default: "" },
    categoryName: { type: String, default: "" },
    // 已有封面地址或本地 blob 地址，由父组件负责回收。
    thumbnail: { type: String, default: "" },
    batchCount: { type: Number, default: 0 },
  },
  computed: {
    icon() { return OUTCOME_TYPE_ICONS[this.type] || "article"; },
    summary() { return outcomeSummary({ description: this.description, content: this.content }); },
  },
};
</script>

<style scoped>
.card-preview {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.card-preview__caption {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--ink-secondary);
}
.card-preview__card {
  overflow: hidden;
  border: 1px solid var(--border);
  border-radius: 12px;
  background: var(--surface);
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
}
.card-preview__thumb {
  position: relative;
  padding-top: 66%;
  background: var(--placeholder);
  overflow: hidden;
}
.card-preview__media {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.card-preview__summary {
  position: absolute;
  inset: 0;
  padding: 2.8rem 1rem 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  background: var(--accent-soft);
}
.card-preview__summary p {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 0.8rem;
  line-height: 1.6;
  color: var(--ink-secondary);
  overflow-wrap: anywhere;
}
.card-preview__symbol { color: var(--pencil); }
.card-preview__type {
  position: absolute;
  top: 0.6rem;
  left: 0.6rem;
  padding: 0.12rem 0.5rem;
  border-radius: 999px;
  background: var(--ink);
  color: var(--surface);
  font-size: 0.7rem;
}
.card-preview__meta {
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  padding: 0.75rem 0.85rem;
  min-width: 0;
}
.card-preview__meta strong {
  font-size: 0.92rem;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-preview__meta span {
  font-size: 0.75rem;
  color: var(--ink-secondary);
}
.card-preview__note {
  font-size: 0.75rem;
  line-height: 1.55;
  color: var(--ink-secondary);
}
</style>
