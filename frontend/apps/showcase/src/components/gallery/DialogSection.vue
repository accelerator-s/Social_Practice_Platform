<!-- 弹窗区 —— 触发 BaseDialog（ESC / 点遮罩 / 关闭按钮均可关）。演示用。 -->
<template>
  <GallerySection
    caption="Dialog"
    desc="点击按钮打开弹窗；ESC、点击遮罩、右上角关闭均可关闭，打开时锁定页面滚动。"
  >
    <div class="row">
      <BaseButton variant="outline" @click="open = true">打开弹窗</BaseButton>
    </div>

    <BaseDialog :open="open" title="确认操作" @close="open = false">
      <p>这是一个演示弹窗，内容与按钮均为写死的示例数据，不发任何请求。</p>
      <template #footer>
        <BaseButton variant="outline" size="sm" @click="open = false">取消</BaseButton>
        <BaseButton variant="solid" size="sm" @click="open = false">确定</BaseButton>
      </template>
    </BaseDialog>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";

export default {
  name: "DialogSection",
  components: { GallerySection, BaseButton, BaseDialog },
  data() {
    return { open: false };
  },
};
</script>

<style scoped>
.row {
  display: flex;
  gap: 0.9rem;
  width: 100%;
}
</style>
