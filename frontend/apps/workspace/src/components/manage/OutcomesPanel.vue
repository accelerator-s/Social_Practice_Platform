<!-- 成果管理面板：列出项目成果及审核状态，负责人或队员可提交待审，只改内存。
     canManage 来自 viewerRole（owner 或 member），是模拟权限。真实审核由 review-console 与后端完成。 -->
<template>
  <div class="outcomes">
    <BaseEmpty v-if="!outcomes.length" text="暂无成果" icon="image" />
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
          重新提交
        </BaseButton>
      </li>
    </ul>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import StatusTag from "../shell/StatusTag.vue";

const TYPE_LABELS = { image: "图片", video: "视频", article: "文章" };

export default {
  name: "OutcomesPanel",
  components: { BaseButton, BaseEmpty, StatusTag },
  props: {
    outcomes: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
  },
  methods: {
    typeLabel(type) {
      return TYPE_LABELS[type] || "成果";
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
