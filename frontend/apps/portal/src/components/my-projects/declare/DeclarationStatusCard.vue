<!-- 申报状态卡：草稿/待审/驳回三态展示，负责人可从这里进入编辑或直接送审。 -->
<template>
  <div class="status-card">
    <div class="status-card__head">
      <StatusTag :status="reviewStatus" />
      <p class="status-card__text">{{ statusText }}</p>
    </div>

    <p v-if="reviewStatus === 'rejected' && reviewNote" class="status-card__note">
      {{ $t("portal.myProjectManage.reviewNote", { note: reviewNote }) }}
    </p>

    <div v-if="canManage && actionable" class="status-card__actions">
      <BaseButton variant="outline" size="sm" :disabled="busy" @click="$emit('edit')">
        {{ $t("portal.myProjectManage.editDeclaration") }}
      </BaseButton>
      <BaseButton size="sm" :loading="busy" @click="$emit('submit')">
        {{ $t("portal.myProjectManage.submitForReview") }}
      </BaseButton>
    </div>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import StatusTag from "../shell/StatusTag.vue";

const STATUS_TEXT_KEYS = {
  draft: "portal.myProjectManage.statusDraft",
  pending: "portal.myProjectManage.statusPending",
  rejected: "portal.myProjectManage.statusRejected",
};

export default {
  name: "DeclarationStatusCard",
  components: { BaseButton, StatusTag },
  props: {
    busy: { type: Boolean, default: false },
    reviewStatus: { type: String, required: true },
    reviewNote: { type: String, default: "" },
    canManage: { type: Boolean, default: false },
  },
  computed: {
    statusText() {
      const key = STATUS_TEXT_KEYS[this.reviewStatus];
      return key ? this.$t(key) : "";
    },
    actionable() {
      return ["draft", "rejected"].includes(this.reviewStatus);
    },
  },
};
</script>

<style scoped>
.status-card {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  padding: 1.2rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.status-card__head {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
}
.status-card__text {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
}
.status-card__note {
  font-size: 0.85rem;
  line-height: 1.6;
  color: var(--danger);
}
.status-card__actions {
  display: flex;
  gap: 0.8rem;
  flex-wrap: wrap;
}
</style>
