<!-- 登录页（模拟）。任何符合格式的账号 + 非空密码都「成功」并跳用户中心。
     mockLogin 不做真实鉴权、不下发真实令牌，仅用于打通前端交互。 -->
<template>
  <AuthLayout
    eyebrow="ZHIXING ACROSS THE LAND"
    title="登录"
    subtitle="登录后查看你的实践项目、成果与通知（模拟，非真实鉴权）。"
  >
    <BaseForm ref="form" :model="form" :rules="rules" @submit="onSubmit">
      <BaseFormItem label="账号 / 学号 / 邮箱" name="account" required for-id="login-account">
        <BaseInput
          id="login-account"
          v-model="form.account"
          :invalid="!!$refs.form && !!$refs.form.errors.account"
          placeholder="如 5190379001 或 zhixing@sjtu.edu.cn"
        />
      </BaseFormItem>

      <BaseFormItem label="密码" name="password" required for-id="login-password">
        <BaseInput
          id="login-password"
          type="password"
          v-model="form.password"
          :invalid="!!$refs.form && !!$refs.form.errors.password"
        />
      </BaseFormItem>

      <p v-if="error" class="auth-login__err">{{ error }}</p>

      <BaseButton type="submit" block :loading="submitting">登录</BaseButton>
    </BaseForm>

    <template #footer>
      <router-link :to="{ name: 'AuthReset' }">忘记密码？</router-link>
      <span class="auth-login__spacer"></span>
      <router-link :to="{ name: 'AuthRegister' }">注册新账号</router-link>
    </template>
  </AuthLayout>
</template>

<script>
import AuthLayout from "@shared/components/application-shell/AuthLayout.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import { required } from "@shared/components/ui/form/validators.js";
import { mockLogin } from "@shared/data/account.js";

export default {
  name: "AuthLogin",
  components: { AuthLayout, BaseForm, BaseFormItem, BaseInput, BaseButton },
  data() {
    return {
      form: { account: "", password: "" },
      rules: { account: [required()], password: [required()] },
      submitting: false,
      error: "",
    };
  },
  methods: {
    async onSubmit() {
      this.submitting = true;
      this.error = "";
      try {
        await mockLogin(this.form);
        this.$router.push({ name: "AccountCenter" });
      } catch (e) {
        this.error = e.message || "登录失败，请重试";
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.auth-login__err {
  font-size: 0.85rem;
  color: var(--danger);
}
.auth-login__spacer {
  flex: 1;
}
</style>
