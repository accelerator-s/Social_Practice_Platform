<template>
  <div class="review-tools">
    <input type="search" :value="value" :placeholder="placeholder" :aria-label="placeholder" @input="$emit('input', $event.target.value)" />
    <span role="status">{{ $t('admin.common.resultCount', { count }) }}</span>
    <BaseButton variant="outline" size="sm" :disabled="loading" @click="$emit('refresh')">{{ $t('admin.common.refresh') }}</BaseButton>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
export default {
  name: "ReviewListTools",
  components: { BaseButton },
  props: {
    value: { type: String, default: "" },
    placeholder: { type: String, required: true },
    count: { type: Number, default: 0 },
    loading: Boolean,
  },
};
</script>

<style scoped>
.review-tools { display: flex; flex-wrap: wrap; align-items: center; gap: .7rem; margin: 1.1rem 0; }
.review-tools input { flex: 1; min-width: min(100%, 15rem); padding: .65rem .8rem; border: 1px solid var(--border); border-radius: 6px; background: var(--surface); color: var(--ink); font: inherit; }
.review-tools input:focus-visible { outline: 2px solid var(--pencil); outline-offset: 2px; }
.review-tools span { font-size: .8rem; color: var(--ink-secondary); }
</style>
