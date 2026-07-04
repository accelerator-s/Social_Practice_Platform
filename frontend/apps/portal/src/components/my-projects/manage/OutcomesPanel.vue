<template>
  <div class="outcomes">
    <BaseEmpty v-if="!outcomes.length" :text="$t('portal.outcomesPanel.empty')" icon="image" />
    <ul v-else class="outcomes__list">
      <li v-for="o in outcomes" :key="o.id" class="outcomes__item">
        <div class="outcomes__id">
          <span class="outcomes__title">{{ o.title }}</span>
          <span class="outcomes__type">{{ typeLabel(o.type) }}</span>
        </div>
        <StatusTag :status="o.status" />
        <BaseButton
          v-if="canManage && o.status === 'rejected'"
          variant="outline"
          size="sm"
          @click="$emit('resubmit', o.id)"
        >
          {{ $t("portal.outcomesPanel.resubmit") }}
        </BaseButton>
      </li>
    </ul>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import StatusTag from "../shell/StatusTag.vue";

const TYPE_KEYS = {
  image: "portal.outcomesPanel.typeImage",
  video: "portal.outcomesPanel.typeVideo",
  article: "portal.outcomesPanel.typeArticle",
};

export default {
  name: "OutcomesPanel",
  components: { BaseButton, BaseEmpty, StatusTag },
  props: {
    outcomes: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
  },
  methods: {
    typeLabel(type) {
      const key = TYPE_KEYS[type];
      return key ? this.$t(key) : this.$t("portal.outcomesPanel.typeDefault");
    },
  },
};
</script>

<style scoped>
.outcomes__list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.outcomes__item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.outcomes__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.outcomes__title {
  font-size: 0.98rem;
}
.outcomes__type {
  font-size: 0.76rem;
  opacity: 0.55;
}
</style>
