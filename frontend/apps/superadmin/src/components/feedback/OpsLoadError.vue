<template>
  <p v-if="stale" class="ops-error" role="status">{{ $t("superadmin.common.stale") }}</p>
  <div v-else class="ops-error" role="alert">
    <span>{{ $t("superadmin.common.loadFailed") }}</span>
    <BaseButton variant="outline" size="sm" @click="$emit('retry')">{{ $t("superadmin.common.retry") }}</BaseButton>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";

export default {
  name: "OpsLoadError",
  components: { BaseButton },
  props: { stale: Boolean },
};
</script>

<style scoped>
.ops-error {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.8rem;
  margin: 1.2rem 0;
  padding: 1rem;
  color: var(--ink-secondary);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  font-size: 0.9rem;
}
</style>
