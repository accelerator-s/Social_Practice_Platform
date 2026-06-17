<template>
  <div class="email-page">
    <PaperBackdrop />
    <main class="email-page__main">
      <router-link class="email-page__back" :to="{ name: 'AccountCenter' }">返回用户中心</router-link>
      <HeadingSeparator caption="修改邮箱" />
      <h1 class="email-page__title">修改邮箱</h1>

      <BaseLoading v-if="loading" text="加载中..." />

      <BaseCard v-else as="section" class="email-page__card" pad="lg" radius="8px">
        <p class="email-page__current">
          当前邮箱
          <strong>{{ user.email }}</strong>
        </p>

        <BaseForm ref="form" :model="form" :rules="rules" @submit="onSubmit">
          <BaseFormItem label="新邮箱" name="email" required for-id="email-new">
            <BaseInput
              id="email-new"
              v-model="form.email"
              type="email"
              :invalid="invalid('email')"
            />
          </BaseFormItem>
          <BaseFormItem label="验证码" name="code" required for-id="email-code">
            <BaseInput
              id="email-code"
              v-model="form.code"
              placeholder="任意 6 位数字"
              :invalid="invalid('code')"
            />
          </BaseFormItem>

          <p v-if="ok" class="email-page__ok">邮箱已更新。</p>
          <p v-if="error" class="email-page__err">{{ error }}</p>

          <BaseButton type="submit" block :loading="submitting">保存邮箱</BaseButton>
        </BaseForm>
      </BaseCard>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, mockChangeEmail } from "@shared/data/account.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import { required, email, pattern } from "@shared/components/ui/form/validators.js";

export default {
  name: "AccountEmail",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseCard,
    BaseForm,
    BaseFormItem,
    BaseInput,
    BaseButton,
    BaseLoading,
  },
  data() {
    return {
      user: null,
      loading: true,
      submitting: false,
      form: { email: "", code: "" },
      rules: {
        email: [required(), email()],
        code: [required(), pattern(/^\d{6}$/, "请输入 6 位数字验证码")],
      },
      ok: false,
      error: "",
    };
  },
  async created() {
    this.user = await fetchCurrentUser();
    this.form.email = this.user.email;
    this.loading = false;
  },
  methods: {
    invalid(field) {
      return !!this.$refs.form && !!this.$refs.form.errors[field];
    },
    async onSubmit() {
      this.submitting = true;
      this.ok = false;
      this.error = "";
      try {
        const res = await mockChangeEmail(this.form);
        this.user = res.user;
        this.ok = true;
      } catch (e) {
        this.error = e.message || "邮箱更新失败，请重试";
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.email-page {
  position: relative;
  min-height: 100%;
}
.email-page__main {
  position: relative;
  z-index: 1;
  max-width: 32rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
}
.email-page__back {
  display: inline-block;
  font-size: 0.9rem;
  opacity: 0.7;
  margin-bottom: 1.4rem;
}
.email-page__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.email-page__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.email-page__card {
  margin-top: 2.3rem;
}
.email-page__current {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  margin-bottom: 1.4rem;
  font-size: 0.85rem;
  opacity: 0.72;
}
.email-page__current strong {
  font-size: 1rem;
  color: var(--ink);
  opacity: 1;
}
.email-page__ok,
.email-page__err {
  font-size: 0.85rem;
  line-height: 1.6;
}
.email-page__ok {
  color: var(--ok);
}
.email-page__err {
  color: var(--danger);
}
</style>
