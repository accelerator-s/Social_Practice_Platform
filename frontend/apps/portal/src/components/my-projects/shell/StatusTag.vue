<!-- 状态标签 —— 把工作台里的项目状态 / 申请状态 / 成果状态 / memberRole 映射为中文标签。
     复用共享 BaseTag 的视觉，仅做文案映射，便于各页一致呈现。 -->
<template>
  <BaseTag :variant="variant">{{ label }}</BaseTag>
</template>

<script>
import BaseTag from "@shared/components/ui/BaseTag.vue";

const LABEL_KEYS = {
  ongoing: "portal.statusTag.ongoing",
  completed: "portal.statusTag.completed",
  recruiting: "portal.statusTag.recruiting",
  paused: "portal.statusTag.paused",
  draft: "portal.statusTag.draft",
  pending: "portal.statusTag.pending",
  approved: "portal.statusTag.approved",
  rejected: "portal.statusTag.rejected",
  cancelled: "portal.statusTag.cancelled",
  active: "portal.statusTag.active",
  removed: "portal.statusTag.removed",
  leave_requested: "portal.statusTag.leave_requested",
  left: "portal.statusTag.left",
  closed: "portal.statusTag.closed",
  declined: "portal.statusTag.declined",
  owner: "portal.statusTag.owner",
  member: "portal.statusTag.member",
};

export default {
  name: "StatusTag",
  components: { BaseTag },
  props: {
    status: { type: String, required: true },
    variant: { type: String, default: "chip" },
  },
  computed: {
    label() {
      const key = LABEL_KEYS[this.status];
      return key ? this.$t(key) : this.status;
    },
  },
};
</script>
