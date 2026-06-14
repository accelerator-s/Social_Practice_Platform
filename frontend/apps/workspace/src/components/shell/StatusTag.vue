<!-- 状态标签 —— 把工作台里的项目状态 / 申请状态 / 成果状态 / viewerRole 映射为中文标签。
     复用共享 BaseTag 的视觉，仅做文案映射，便于各页一致呈现。 -->
<template>
  <BaseTag :variant="variant">{{ label }}</BaseTag>
</template>

<script>
import BaseTag from "@shared/components/ui/BaseTag.vue";

const LABELS = {
  ongoing: "进行中",
  completed: "已完成",
  recruiting: "招募中",
  pending: "待处理",
  approved: "已通过",
  rejected: "已驳回",
  active: "在队",
  removed: "已移除",
  owner: "负责人",
  member: "队员",
  viewer: "访客",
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
      return LABELS[this.status] || this.status;
    },
  },
};
</script>
