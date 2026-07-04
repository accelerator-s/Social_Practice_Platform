<template>
  <div class="recruit">
    <BaseEmpty v-if="!applications.length" :text="$t('portal.recruitmentPanel.empty')" icon="clipboard" />
    <ul v-else class="recruit__list">
      <li v-for="a in applications" :key="a.id" class="recruit__item">
        <div class="recruit__head">
          <div class="recruit__id">
            <span class="recruit__name">{{ a.name }}</span>
            <span class="recruit__sid">{{ a.studentId }}</span>
          </div>
          <StatusTag :status="a.status" />
        </div>
        <p class="recruit__note">{{ a.note }}</p>
        <div v-if="canManage && a.status === 'pending'" class="recruit__actions">
          <BaseButton variant="solid" size="sm" @click="$emit('decide', { id: a.id, status: 'approved' })">
            {{ $t("portal.recruitmentPanel.approve") }}
          </BaseButton>
          <BaseButton variant="outline" size="sm" @click="$emit('decide', { id: a.id, status: 'rejected' })">
            {{ $t("portal.recruitmentPanel.reject") }}
          </BaseButton>
        </div>
      </li>
    </ul>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import StatusTag from "../shell/StatusTag.vue";

export default {
  name: "RecruitmentPanel",
  components: { BaseButton, BaseEmpty, StatusTag },
  props: {
    applications: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
  },
};
</script>

<style scoped>
.recruit__list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.recruit__item {
  padding: 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.recruit__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.8rem;
}
.recruit__id {
  display: flex;
  flex-direction: column;
}
.recruit__name {
  font-size: 0.98rem;
}
.recruit__sid {
  font-size: 0.76rem;
  opacity: 0.55;
}
.recruit__note {
  font-size: 0.9rem;
  opacity: 0.8;
  margin-top: 0.6rem;
}
.recruit__actions {
  display: flex;
  gap: 0.6rem;
  margin-top: 0.8rem;
}
</style>
