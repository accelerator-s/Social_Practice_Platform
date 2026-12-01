<!-- 审核状态标签：把审核状态映射为中文标签，复用共享 BaseTag 视觉。 -->
<template>
  <BaseTag :variant="variant">{{ label }}</BaseTag>
</template>

<script>
import BaseTag from "@shared/components/ui/BaseTag.vue";

const STATUS_KEYS = [
  "pending",
  "approved",
  "rejected",
  "active",
  "handled",
  "image",
  "video",
  "article",
];

export default {
  name: "ReviewStatusTag",
  components: { BaseTag },
  props: {
    status: { type: String, required: true },
    variant: { type: String, default: "chip" },
  },
  computed: {
    label() {
      if (["text", "link", "article"].includes(this.status)) return this.$t(`outcome.${this.status}`);
      return STATUS_KEYS.includes(this.status)
        ? this.$t(`admin.statusTag.${this.status}`)
        : this.status;
    },
  },
};
</script>
