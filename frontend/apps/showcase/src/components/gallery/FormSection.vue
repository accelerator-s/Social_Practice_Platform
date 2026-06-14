<!-- 表单区 —— 可交互演示表单：留空提交触发字段级校验，全部合法弹成功框。
     纯前端：validators 在内存里跑，不发任何请求、不存储。示例数据写死。 -->
<template>
  <GallerySection
    caption="Form"
    desc="字段族加纯前端校验。留空或邮箱非法时显示字段级红字错误，全部合法则弹成功框，不发请求。"
  >
    <BaseCard class="form-frame" pad="lg">
      <BaseForm :model="form" :rules="rules" @submit="onSubmit">
        <BaseFormItem label="姓名" name="name" for-id="demo-name" required>
          <BaseInput
            id="demo-name"
            v-model="form.name"
            :invalid="!!$refs.form && !!$refs.form.errors.name"
            placeholder="请输入姓名"
          />
        </BaseFormItem>

        <BaseFormItem label="邮箱" name="email" for-id="demo-email" required>
          <BaseInput
            id="demo-email"
            v-model="form.email"
            type="email"
            placeholder="name@example.com"
          />
        </BaseFormItem>

        <BaseFormItem label="意向方向" name="topic" for-id="demo-topic" required>
          <BaseSelect
            id="demo-topic"
            v-model="form.topic"
            :options="topics"
            placeholder="请选择"
          />
        </BaseFormItem>

        <BaseFormItem label="留言" name="message" for-id="demo-message">
          <BaseTextarea
            id="demo-message"
            v-model="form.message"
            :rows="3"
            placeholder="可选"
          />
        </BaseFormItem>

        <BaseButton type="submit" variant="solid" block>提交（演示）</BaseButton>
      </BaseForm>
    </BaseCard>

    <BaseDialog :open="done" title="提交成功（演示）" size="sm" @close="done = false">
      <p>表单通过前端校验。这是纯演示，未发送任何请求、未存储数据。</p>
      <template #footer>
        <BaseButton variant="solid" size="sm" @click="done = false">好的</BaseButton>
      </template>
    </BaseDialog>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import { required, email } from "@shared/components/ui/form/validators.js";

export default {
  name: "FormSection",
  components: {
    GallerySection,
    BaseCard,
    BaseButton,
    BaseDialog,
    BaseForm,
    BaseFormItem,
    BaseInput,
    BaseTextarea,
    BaseSelect,
  },
  data() {
    return {
      form: { name: "", email: "", topic: "", message: "" },
      topics: [
        { value: "edu", label: "红色教育" },
        { value: "env", label: "环境保护" },
        { value: "rural", label: "乡村振兴" },
      ],
      rules: {
        name: [required("请填写姓名")],
        email: [required("请填写邮箱"), email()],
        topic: [required("请选择方向")],
      },
      done: false,
    };
  },
  methods: {
    onSubmit() {
      this.done = true;
    },
  },
};
</script>

<style scoped>
.form-frame {
  width: 28rem;
  max-width: 100%;
}
</style>
