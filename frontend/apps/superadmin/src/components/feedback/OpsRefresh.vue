<template>
  <div class="ops-refresh">
    <span v-if="updatedAt" role="status">{{ $t("superadmin.common.updated", { time }) }}</span>
    <BaseButton variant="outline" size="sm" :disabled="busy" @click="$emit('refresh')">
      {{ $t("superadmin.common.refresh") }}
    </BaseButton>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";

export default {
  name: "OpsRefresh",
  components: { BaseButton },
  props: { updatedAt: Number, busy: Boolean },
  computed: {
    time() {
      return new Date(this.updatedAt).toLocaleTimeString(this.$i18n.locale, { hour12: false });
    },
  },
};
</script>

<style scoped>
.ops-refresh {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.8rem;
  margin-top: 1rem;
  color: var(--ink-secondary);
  font-size: 0.82rem;
  font-variant-numeric: tabular-nums;
}
</style>
