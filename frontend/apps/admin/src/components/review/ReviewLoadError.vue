<template>
  <div class="review-load-error" role="alert">
    <p>{{ message }}</p>
    <BaseButton variant="outline" size="sm" @click="$emit('retry')">{{ $t('admin.common.retry') }}</BaseButton>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
export default {
  name: "ReviewLoadError",
  components: { BaseButton },
  props: { message: { type: String, required: true } },
};
</script>

<style scoped>
.review-load-error { margin: 1.2rem 0; padding: 1rem; border: 1px solid var(--border); border-radius: 8px; }
.review-load-error p { margin-bottom: .8rem; color: var(--danger); overflow-wrap: anywhere; }
</style>
