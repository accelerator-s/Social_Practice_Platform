<!-- 成员管理面板：列出成员，负责人可移除，只改内存，刷新后还原。
     canManage 来自 viewerRole==='owner'，是模拟权限。 -->
<template>
  <div class="members">
    <BaseEmpty v-if="!members.length" text="暂无成员" icon="users" />
    <ul v-else class="members__list">
      <li v-for="m in members" :key="m.id" class="members__item">
        <div class="members__id">
          <span class="members__name">{{ m.name }}</span>
          <span class="members__sid">{{ m.studentId }}</span>
        </div>
        <StatusTag :status="m.role === '负责人' ? 'owner' : 'member'" />
        <StatusTag :status="m.status" />
        <BaseButton
          v-if="canManage && m.role !== '负责人' && m.status === 'active'"
          variant="outline"
          size="sm"
          @click="$emit('remove', m.id)"
        >
          移除
        </BaseButton>
      </li>
    </ul>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import StatusTag from "../shell/StatusTag.vue";

export default {
  name: "MembersPanel",
  components: { BaseButton, BaseEmpty, StatusTag },
  props: {
    members: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
  },
};
</script>

<style scoped>
.members__list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.members__item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.members__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.members__name {
  font-size: 0.98rem;
}
.members__sid {
  font-size: 0.76rem;
  opacity: 0.55;
}
</style>
