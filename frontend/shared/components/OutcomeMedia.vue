<template>
  <div class="outcome-media">
    <img v-if="item.type === 'image' && url" :src="url" :alt="item.title" loading="lazy" />
    <video v-else-if="item.type === 'video' && url" :src="url" :poster="cover || undefined" controls preload="metadata"></video>
    <MarkdownView v-else-if="item.type === 'text'" :source="item.content || ''" />
    <template v-else-if="item.type === 'article'">
      <template v-if="isPdf">
        <OutcomePdf :url="url" :title="item.title" />
        <p>{{ $t('outcome.pdfHint') }}</p>
      </template>
      <template v-else-if="item.documentText">
        <p>{{ $t('outcome.wordHint') }}</p>
        <pre class="outcome-media__document">{{ item.documentText }}</pre>
      </template>
      <a v-if="url" :href="url" target="_blank" rel="noopener noreferrer">{{ $t('outcome.download') }}<template v-if="item.originalFileName"> · {{ item.originalFileName }}</template></a>
    </template>
    <template v-else-if="item.type === 'link' && url">
      <div class="outcome-media__link">
        <img v-if="cover" :src="cover" :alt="item.title" loading="lazy" />
        <strong>{{ host }}</strong>
        <a :href="url" target="_blank" rel="noopener noreferrer">{{ $t('outcome.open') }} ↗</a>
      </div>
      <p>{{ $t('outcome.embedHint') }}</p>
      <BaseButton variant="outline" size="sm" @click="embedded = !embedded">{{ $t(embedded ? 'outcome.hide' : 'outcome.embed') }}</BaseButton>
      <iframe v-if="embedded" :src="url" :title="item.title" sandbox="" referrerpolicy="no-referrer" loading="lazy"></iframe>
    </template>
  </div>
</template>
<script>
import BaseButton from "./ui/BaseButton.vue";
import OutcomePdf from "./OutcomePdf.vue";
import MarkdownView from "./markdown/MarkdownView.vue";
import { safeOutcomeUrl } from "../data/outcome-media.js";
export default {
  name: "OutcomeMedia", components: { MarkdownView, OutcomePdf, BaseButton },
  props: { item: { type: Object, required: true } },
  data: () => ({ embedded: false }),
  computed: {
    url() { return safeOutcomeUrl(this.item.url || this.item.sourceUrl); },
    cover() { return safeOutcomeUrl(this.item.cover || this.item.thumbnail); },
    isPdf() { return this.item.mediaType === 'application/pdf' && /^\/api\/outcomes\/\d+\/(?:versions\/\d+\/)?resource$/.test(this.url); },
    host() { try { return new URL(this.url).hostname; } catch { return ''; } },
  },
  watch: { 'item.id'() { this.embedded = false; } },
};
</script>
<style scoped>
.outcome-media { overflow-wrap: anywhere; min-width: 0; }
.outcome-media > img, .outcome-media video { width: 100%; max-height: 38rem; object-fit: contain; background: var(--surface); border-radius: 8px; }
.outcome-media iframe { width: 100%; height: 65vh; min-height: 24rem; border: 1px solid var(--border); border-radius: 8px; background: white; margin: 1rem 0; }
.outcome-media p { color: var(--ink-secondary); margin: .8rem 0; line-height: 1.7; }
.outcome-media__document { white-space: pre-wrap; font: inherit; line-height: 1.9; padding: 1.5rem; max-height: 60vh; overflow: auto; background: var(--surface); border: 1px solid var(--border); }
.outcome-media__link { display: flex; flex-direction: column; gap: 1rem; padding: 1.5rem; border: 1px solid var(--border); border-radius: 8px; }
.outcome-media__link img { width: 100%; max-height: 15rem; object-fit: cover; }
</style>
