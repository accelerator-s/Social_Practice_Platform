<template>
  <div class="profile-edit">
    <main class="profile-edit__main">
      <BaseBackLink class="profile-edit__back" @click="goLogin">
        {{ $t("portal.accountProfileEdit.back") }}
      </BaseBackLink>

      <div class="profile-edit__stage">
        <header class="profile-edit__header">
          <div class="profile-edit__heading">{{ $t("portal.accountProfileEdit.heading") }}</div>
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
            <BaseFormItem :label="$t('portal.accountProfileEdit.studentId')" name="studentId" for-id="profile-student-id">
              <BaseInput id="profile-student-id" v-model="form.studentId" :invalid="invalid('studentId')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.phone')" name="phone" for-id="profile-phone">
              <BaseInput id="profile-phone" v-model="form.phone" :invalid="invalid('phone')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.college')" name="college" for-id="profile-college">
              <BaseInput id="profile-college" v-model="form.college" :invalid="invalid('college')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.accountProfileEdit.grade')" name="grade" for-id="profile-grade">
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
          <BaseButton block @click="goLogin">{{ $t("portal.accountProfileEdit.back") }}</BaseButton>
        </BaseCard>
      </div>
    </main>
  </div>
</template>

<script>
import { fetchProfileSetup, completeProfileSetup } from "@shared/data/account.js";
import { goToAppRoute } from "@shared/navigation/app-links.js";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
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
    BaseBackLink,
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
      setupCode: "",
      avatar: null,
      form: { name: "", studentId: "", phone: "", college: "", grade: "", bio: "" },
      rules: {
        name: [required(), maxLen(80, this.$t("portal.accountProfileEdit.tooLong"))],
        studentId: [maxLen(32, this.$t("portal.accountProfileEdit.tooLong"))],
        phone: [maxLen(32, this.$t("portal.accountProfileEdit.tooLong"))],
        college: [maxLen(120, this.$t("portal.accountProfileEdit.tooLong"))],
        grade: [maxLen(40, this.$t("portal.accountProfileEdit.tooLong"))],
        bio: [maxLen(500, this.$t("portal.accountProfileEdit.tooLong"))],
      },
      ok: false,
      error: "",
    };
  },
  async created() {
    const match = window.location.hash.match(/^#setup=(.+)$/);
    this.setupCode = match ? decodeURIComponent(match[1]) : "";
    if (this.setupCode) history.replaceState(null, "", window.location.pathname + window.location.search);
    try {
      this.user = await fetchProfileSetup(this.setupCode);
      this.form.name = this.user.name || "";
    } catch (e) {
      this.error = e.message || this.$t("portal.accountProfileEdit.invalidSetup");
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
        await completeProfileSetup(this.setupCode, this.form, this.avatar);
        this.setupCode = "";
        this.ok = true;
        goToAppRoute("login", { locale: this.$route.params.locale });
      } catch (e) {
        this.error = e.message || this.$t("portal.accountProfileEdit.saveFailed");
      } finally {
        this.submitting = false;
      }
    },
    goLogin() {
      goToAppRoute("login", { locale: this.$route.params.locale });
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
  padding: 4.8rem 2rem 4rem;
}
.profile-edit__back {
  margin-left: 0.1rem;
  margin-bottom: 1rem;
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
  grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr));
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
    padding-top: 4.4rem;
  }
  .profile-edit__back {
    margin-bottom: 0.9rem;
  }
}
</style>
