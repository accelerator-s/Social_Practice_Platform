<!-- 审核状态标签 —— 把审核状态映射为中文标签，复用共享 BaseTag 视觉。 -->
<template>
  <BaseTag :variant="variant">{{ label }}</BaseTag>
</template>

<script>
import BaseTag from "@shared/components/ui/BaseTag.vue";

const LABELS = {
  pending: "待审核",
  approved: "已通过",
  rejected: "已驳回",
  active: "待处置",
  handled: "已处置",
  image: "图片",
  video: "视频",
  article: "文章",
};

export default {
  name: "ReviewStatusTag",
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
