<template>
  <div class="email-page">
    <main class="email-page__main">
      <router-link class="email-page__back" :to="{ name: 'AccountCenter' }">
        返回用户中心
      </router-link>

      <div class="email-page__stage">
        <header class="email-page__header">
          <div class="email-page__heading">修改邮箱</div>
        </header>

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
      </div>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, mockChangeEmail } from "@shared/data/account.js";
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
  min-height: 100%;
  padding: 4.8rem 2rem 4rem;
}
.email-page__back {
  display: inline-block;
  margin-left: 0.1rem;
  margin-bottom: 1rem;
  font-size: 1.08rem;
  line-height: 1.4;
  opacity: 0.72;
}
.email-page__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.email-page__stage {
  width: min(100%, 32rem);
  margin: 0 auto;
  transform: translateY(4.2rem);
}
.email-page__header {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.4rem;
  text-align: center;
}
.email-page__heading {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.65rem, 3vw, 2.15rem);
  line-height: 1.15;
  color: var(--ink);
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
@media (max-width: 48rem) {
  .email-page__main {
    padding-top: 4.4rem;
  }
  .email-page__stage {
    transform: none;
  }
  .email-page__back {
    margin-bottom: 0.9rem;
  }
}
</style>
