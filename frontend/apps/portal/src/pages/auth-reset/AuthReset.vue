<!-- 找回密码页（模拟）。输入邮箱后「发送重置链接」。
     mockRequestReset 不真正发邮件，只校验邮箱格式并返回成功。 -->
<template>
  <AuthLayout
    eyebrow="ZHIXING ACROSS THE LAND"
    title="找回密码"
    subtitle="输入注册邮箱，我们会发送重置链接（模拟，不会真正发邮件）。"
  >
    <BaseForm ref="form" :model="form" :rules="rules" @submit="onSubmit">
      <BaseFormItem label="注册邮箱" name="email" required for-id="reset-email">
        <BaseInput
          id="reset-email"
          type="email"
          v-model="form.email"
          :invalid="!!$refs.form && !!$refs.form.errors.email"
        />
      </BaseFormItem>

      <p v-if="sentTo" class="auth-reset__ok">重置链接已发送至 {{ sentTo }}（模拟）。</p>
      <p v-if="error" class="auth-reset__err">{{ error }}</p>

      <BaseButton type="submit" block :loading="submitting">发送重置链接</BaseButton>
    </BaseForm>

    <template #footer>
      <router-link :to="{ name: 'AuthLogin' }">返回登录</router-link>
    </template>
  </AuthLayout>
</template>

<script>
import AuthLayout from "@shared/components/application-shell/AuthLayout.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import { required, email } from "@shared/components/ui/form/validators.js";
import { mockRequestReset } from "@shared/data/account.js";

export default {
  name: "AuthReset",
  components: { AuthLayout, BaseForm, BaseFormItem, BaseInput, BaseButton },
  data() {
    return {
      form: { email: "" },
      rules: { email: [required(), email()] },
      submitting: false,
      sentTo: "",
      error: "",
    };
  },
  methods: {
    async onSubmit() {
      this.submitting = true;
      this.error = "";
      this.sentTo = "";
      try {
        const res = await mockRequestReset(this.form.email);
        this.sentTo = res.sentTo;
      } catch (e) {
        this.error = e.message || "发送失败，请重试";
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.auth-reset__ok {
  font-size: 0.85rem;
  color: var(--ok);
}
.auth-reset__err {
  font-size: 0.85rem;
  color: var(--danger);
}
</style>
