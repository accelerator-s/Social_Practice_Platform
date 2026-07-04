<template>
  <div class="password-page">
    <main class="password-page__main">
      <button class="password-page__back" type="button" @click="goAccountCenter">
        {{ $t("portal.accountPassword.back") }}
      </button>

      <div class="password-page__stage">
        <header class="password-page__header">
          <div class="password-page__heading">{{ $t("portal.accountPassword.heading") }}</div>
        </header>

        <BaseLoading v-if="loading" :text="$t('portal.accountPassword.loading')" />

        <BaseCard v-else as="section" class="password-page__card" pad="lg" radius="8px">
          <p class="password-page__current">
            {{ $t("portal.accountPassword.boundEmail") }}
            <strong>{{ user.email }}</strong>
          </p>

          <BaseForm ref="form" :model="form" :rules="rules" @submit="onSubmit">
            <BaseFormItem :label="$t('portal.accountPassword.currentPassword')" name="currentPassword" required for-id="password-current">
              <BaseInput
                id="password-current"
                v-model="form.currentPassword"
                type="password"
                :invalid="invalid('currentPassword')"
              />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountPassword.newPassword')" name="newPassword" required for-id="password-new">
              <BaseInput
                id="password-new"
                v-model="form.newPassword"
                type="password"
                :placeholder="$t('portal.accountPassword.newPasswordPlaceholder')"
                :invalid="invalid('newPassword')"
              />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountPassword.confirmPassword')" name="confirmPassword" required for-id="password-confirm">
              <BaseInput
                id="password-confirm"
                v-model="form.confirmPassword"
                type="password"
                :invalid="invalid('confirmPassword')"
              />
            </BaseFormItem>

            <p v-if="ok" class="password-page__ok">{{ $t("portal.accountPassword.updated") }}</p>
            <p v-if="error" class="password-page__err">{{ error }}</p>

            <BaseButton type="submit" block :loading="submitting">{{ $t("portal.accountPassword.submit") }}</BaseButton>
          </BaseForm>
        </BaseCard>
      </div>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, mockChangePassword } from "@shared/data/account.js";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import { required, minLen } from "@shared/components/ui/form/validators.js";

export default {
  name: "AccountPassword",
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
      form: { currentPassword: "", newPassword: "", confirmPassword: "" },
      rules: {
        currentPassword: [required()],
        newPassword: [required(), minLen(6, this.$t("portal.accountPassword.newPasswordMin"))],
        confirmPassword: [
          required(),
          (value) =>
            value === this.form.newPassword
              ? null
              : this.$t("portal.accountPassword.passwordMismatch"),
        ],
      },
      ok: false,
      error: "",
    };
  },
  async created() {
    this.user = await fetchCurrentUser();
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
        await mockChangePassword(this.form);
        this.ok = true;
        this.form = { currentPassword: "", newPassword: "", confirmPassword: "" };
        if (this.$refs.form) this.$refs.form.clearErrors();
      } catch (e) {
        this.error = e.message || this.$t("portal.accountPassword.updateFailed");
      } finally {
        this.submitting = false;
      }
    },
    goAccountCenter() {
      this.$router.push(this.$loc({ name: this.$routes.portal.account.profile }));
    },
  },
};
</script>

<style scoped>
.password-page {
  position: relative;
  min-height: 100%;
}
.password-page__main {
  position: relative;
  z-index: 1;
  min-height: 100%;
  padding: 4.8rem 2rem 4rem;
}
.password-page__back {
  display: inline-block;
  margin-left: 0.1rem;
  margin-bottom: 1rem;
  border: 0;
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 1.08rem;
  line-height: 1.4;
  opacity: 0.72;
  cursor: pointer;
}
.password-page__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.password-page__stage {
  width: min(100%, 32rem);
  margin: 0 auto;
  transform: translateY(4.2rem);
}
.password-page__header {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.4rem;
  text-align: center;
}
.password-page__heading {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.65rem, 3vw, 2.15rem);
  line-height: 1.15;
  color: var(--ink);
}
.password-page__current {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  margin-bottom: 1.4rem;
  font-size: 0.85rem;
  opacity: 0.72;
}
.password-page__current strong {
  font-size: 1rem;
  color: var(--ink);
  opacity: 1;
}
.password-page__ok,
.password-page__err {
  font-size: 0.85rem;
  line-height: 1.6;
}
.password-page__ok {
  color: var(--ok);
}
.password-page__err {
  color: var(--danger);
}
@media (max-width: 48rem) {
  .password-page__main {
    padding-top: 4.4rem;
  }
  .password-page__stage {
    transform: none;
  }
  .password-page__back {
    margin-bottom: 0.9rem;
  }
}
</style>
