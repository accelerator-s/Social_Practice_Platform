<!-- 注册页（模拟）。校验邮箱格式与两次密码一致；成功后进入邮箱验证步骤。
     mockRegister / mockVerifyEmail 不发真实邮件、不落库，任意 6 位数字即通过。 -->
<template>
  <AuthLayout
    eyebrow="ZHIXING ACROSS THE LAND"
    :title="step === 'form' ? '注册' : '验证邮箱'"
    :subtitle="
      step === 'form'
        ? '用校园邮箱注册，注册后需完成邮箱验证（模拟，非真实邮件）。'
        : `验证码已发送至 ${form.email}（模拟，输入任意 6 位数字即可）。`
    "
  >
    <BaseForm
      v-if="step === 'form'"
      ref="form"
      :model="form"
      :rules="rules"
      @submit="onRegister"
    >
      <BaseFormItem label="姓名" name="name" required for-id="reg-name">
        <BaseInput id="reg-name" v-model="form.name" :invalid="invalid('name')" />
      </BaseFormItem>
      <BaseFormItem label="邮箱" name="email" required for-id="reg-email">
        <BaseInput id="reg-email" type="email" v-model="form.email" :invalid="invalid('email')" />
      </BaseFormItem>
      <BaseFormItem label="密码" name="password" required for-id="reg-pass">
        <BaseInput id="reg-pass" type="password" v-model="form.password" :invalid="invalid('password')" />
      </BaseFormItem>
      <BaseFormItem label="确认密码" name="confirm" required for-id="reg-confirm">
        <BaseInput id="reg-confirm" type="password" v-model="form.confirm" :invalid="invalid('confirm')" />
      </BaseFormItem>

      <p v-if="error" class="auth-register__err">{{ error }}</p>
      <BaseButton type="submit" block :loading="submitting">注册</BaseButton>
    </BaseForm>

    <form v-else class="auth-register__verify" novalidate @submit.prevent="onVerify">
      <BaseFormItem label="6 位验证码" :error="codeError" for-id="reg-code">
        <BaseInput id="reg-code" v-model="code" :invalid="!!codeError" placeholder="如 123456" />
      </BaseFormItem>
      <BaseButton type="submit" block :loading="submitting">完成验证</BaseButton>
    </form>

    <template #footer>
      <span>已有账号？</span>
      <router-link :to="{ name: 'AuthLogin' }">去登录</router-link>
    </template>

    <BaseDialog :open="done" title="注册完成" @close="goLogin">
      <p>邮箱验证成功！现在可以登录使用平台（模拟数据，非真实账户）。</p>
      <template #footer>
        <BaseButton @click="goLogin">去登录</BaseButton>
      </template>
    </BaseDialog>
  </AuthLayout>
</template>

<script>
import AuthLayout from "@shared/components/application-shell/AuthLayout.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import { required, email, minLen } from "@shared/components/ui/form/validators.js";
import { mockRegister, mockVerifyEmail } from "@shared/data/account.js";

export default {
  name: "AuthRegister",
  components: { AuthLayout, BaseForm, BaseFormItem, BaseInput, BaseButton, BaseDialog },
  data() {
    return {
      step: "form",
      form: { name: "", email: "", password: "", confirm: "" },
      rules: {
        name: [required()],
        email: [required(), email()],
        password: [required(), minLen(6, "密码至少 6 位")],
        confirm: [required()],
      },
      code: "",
      codeError: "",
      submitting: false,
      error: "",
      done: false,
    };
  },
  methods: {
    invalid(field) {
      return !!this.$refs.form && !!this.$refs.form.errors[field];
    },
    async onRegister() {
      this.submitting = true;
      this.error = "";
      try {
        await mockRegister(this.form);
        this.step = "verify";
      } catch (e) {
        this.error = e.message || "注册失败，请重试";
      } finally {
        this.submitting = false;
      }
    },
    async onVerify() {
      this.submitting = true;
      this.codeError = "";
      try {
        await mockVerifyEmail(this.code);
        this.done = true;
      } catch (e) {
        this.codeError = e.message || "验证码错误";
      } finally {
        this.submitting = false;
      }
    },
    goLogin() {
      this.done = false;
      this.$router.push({ name: "AuthLogin" });
    },
  },
};
</script>

<style scoped>
.auth-register__err {
  font-size: 0.85rem;
  color: var(--danger);
}
.auth-register__verify {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}
</style>
