<template>
  <div class="profile-edit">
    <main class="profile-edit__main">
      <div class="profile-edit__stage">
        <header class="profile-edit__header">
          <h1 class="profile-edit__heading">{{ $t("portal.accountProfileEdit.heading") }}</h1>
        </header>

        <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

        <BaseCard v-else-if="user" as="section" class="profile-edit__card" pad="lg" radius="8px">
          <dl class="profile-edit__locked">
            <div>
              <dt>{{ $t("portal.accountProfileEdit.email") }}</dt>
              <dd>{{ user.email }}</dd>
            </div>
          </dl>
          <p class="profile-edit__locked-hint">{{ $t("portal.accountProfileEdit.setupHint") }}</p>

          <BaseForm ref="form" :model="form" :rules="rules" @submit="onSubmit">
            <BaseFormItem :label="$t('portal.accountProfileEdit.name')" name="name" required for-id="profile-name">
              <BaseInput id="profile-name" v-model="form.name" :invalid="invalid('name')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.studentId')" name="studentId" required for-id="profile-student-id">
              <BaseInput id="profile-student-id" v-model="form.studentId" :disabled="studentIdLocked" :invalid="invalid('studentId')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.phone')" name="phone" required for-id="profile-phone">
              <BaseInput id="profile-phone" v-model="form.phone" :invalid="invalid('phone')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.college')" name="college" required for-id="profile-college">
              <BaseInput id="profile-college" v-model="form.college" :invalid="invalid('college')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.grade')" name="grade" required for-id="profile-grade">
              <BaseInput id="profile-grade" v-model="form.grade" :invalid="invalid('grade')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.bio')" name="bio" for-id="profile-bio">
              <BaseTextarea id="profile-bio" v-model="form.bio" :rows="4" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.avatar')" for-id="profile-avatar">
              <input id="profile-avatar" type="file" accept="image/png,image/jpeg" @change="onAvatarChange" />
            </BaseFormItem>

            <p v-if="ok" class="profile-edit__ok">{{ $t("portal.accountProfileEdit.saved") }}</p>
            <p v-if="error" class="profile-edit__err">{{ error }}</p>

            <BaseButton type="submit" block :loading="submitting">
              {{ $t("portal.accountProfileEdit.submit") }}
            </BaseButton>
          </BaseForm>
        </BaseCard>
        <BaseCard v-else as="section" class="profile-edit__card" pad="lg" radius="8px">
          <p class="profile-edit__err">{{ error }}</p>
        </BaseCard>
      </div>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, completeProfileSetup } from "@shared/data/account.js";
import { resumeAppRoute } from "@shared/navigation/app-links.js";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import { required, maxLen } from "@shared/components/ui/form/validators.js";

export default {
  name: "AccountProfileEdit",
  components: {
    BaseCard,
    BaseForm,
    BaseFormItem,
    BaseInput,
    BaseTextarea,
    BaseButton,
    BaseLoading,
  },
  data() {
    return {
      user: null,
      loading: true,
      submitting: false,
      avatar: null,
      form: { name: "", studentId: "", phone: "", college: "", grade: "", bio: "" },
      rules: {
        name: [required(this.$t("portal.accountProfileEdit.required")), maxLen(80, this.$t("portal.accountProfileEdit.tooLong"))],
        studentId: [required(this.$t("portal.accountProfileEdit.required")), maxLen(32, this.$t("portal.accountProfileEdit.tooLong"))],
        phone: [required(this.$t("portal.accountProfileEdit.required")), maxLen(32, this.$t("portal.accountProfileEdit.tooLong"))],
        college: [required(this.$t("portal.accountProfileEdit.required")), maxLen(120, this.$t("portal.accountProfileEdit.tooLong"))],
        grade: [required(this.$t("portal.accountProfileEdit.required")), maxLen(40, this.$t("portal.accountProfileEdit.tooLong"))],
        bio: [maxLen(500, this.$t("portal.accountProfileEdit.tooLong"))],
      },
      ok: false,
      error: "",
    };
  },
  computed: {
    studentIdLocked() {
      return !!(this.user && this.user.studentId);
    },
  },
  async created() {
    try {
      this.user = await fetchCurrentUser();
      for (const field of Object.keys(this.form)) this.form[field] = this.user[field] || "";
    } catch (e) {
      this.error = e.message || this.$t("portal.accountProfileEdit.loadFailed");
    } finally {
      this.loading = false;
    }
  },
  methods: {
    onAvatarChange(event) {
      const file = event.target.files && event.target.files[0];
      this.error = "";
      if (!file) { this.avatar = null; return; }
      if (!["image/png", "image/jpeg"].includes(file.type) || file.size > 2 * 1024 * 1024) {
        event.target.value = "";
        this.avatar = null;
        this.error = this.$t("portal.accountProfileEdit.invalidAvatar");
        return;
      }
      this.avatar = file;
    },
    invalid(field) {
      return !!this.$refs.form && !!this.$refs.form.errors[field];
    },
    async onSubmit() {
      this.submitting = true;
      this.ok = false;
      this.error = "";
      try {
        await completeProfileSetup(this.form, this.avatar);
        this.ok = true;
        resumeAppRoute(this.$route.query.returnTo, this.$route.params.locale);
      } catch (e) {
        this.error = e.message || this.$t("portal.accountProfileEdit.saveFailed");
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.profile-edit {
  position: relative;
  min-height: 100%;
}
.profile-edit__main {
  position: relative;
  z-index: 1;
  min-height: 100%;
  padding: var(--page-content-top) 2rem 4rem;
}
.profile-edit__stage {
  width: min(100%, 34rem);
  margin: 0 auto;
}
.profile-edit__header {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.4rem;
  text-align: center;
}
.profile-edit__heading {
  font-weight: 700;
  font-size: clamp(1.65rem, 3vw, 2.15rem);
  line-height: 1.15;
  color: var(--ink);
}
.profile-edit__locked {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 9rem), 1fr));
  gap: 0.9rem;
}
.profile-edit__locked dt {
  font-size: 0.72rem;
  letter-spacing: 0.1em;
  opacity: 0.55;
}
.profile-edit__locked dd {
  font-size: 0.95rem;
  margin-top: 0.2rem;
}
.profile-edit__locked-hint {
  margin: 0.8rem 0 1.4rem;
  padding-bottom: 1.2rem;
  border-bottom: 1px solid var(--border);
  font-size: 0.8rem;
  opacity: 0.6;
}
.profile-edit__ok,
.profile-edit__err {
  font-size: 0.85rem;
  line-height: 1.6;
}
.profile-edit__ok {
  color: var(--ok);
}
.profile-edit__err {
  color: var(--danger);
}
@media (max-width: 48rem) {
  .profile-edit__main {
    padding-top: var(--page-content-top);
  }
}
</style>
