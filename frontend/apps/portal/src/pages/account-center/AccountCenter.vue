<template>
  <div class="account">
    <main class="account__main">
      <HeadingSeparator :caption="$t('portal.accountCenter.caption')" />
      <h1 class="account__title">{{ $t("portal.accountCenter.title") }}</h1>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <template v-else-if="user">
        <BaseCard as="section" class="account__profile" pad="lg" radius="12px">
          <div class="account__avatar-wrap">
            <img
              v-if="user.avatarUrl && !avatarBroken"
              class="account__avatar account__avatar--img"
              :src="user.avatarUrl"
              :alt="user.name"
              @error="avatarBroken = true"
            />
            <div v-else class="account__avatar">
              {{ avatarInitial(user.name) }}
            </div>
            <button
              class="account__edit account__edit--avatar"
              type="button"
              :aria-label="$t('portal.accountCenter.changeAvatar')"
              :title="$t('portal.accountCenter.changeAvatar')"
              @click="goProfilePage($routes.portal.account.avatar)"
            >
              <BaseIcon name="edit" :size="14" />
            </button>
          </div>
          <div class="account__id">
            <div class="account__name-row">
              <template v-if="editField !== 'name'">
                <h2 class="account__name" :class="{ 'account__unset': !user.name }">
                  {{ user.name || $t("portal.accountCenter.nameNotSet") }}
                </h2>
                <button class="account__edit" type="button" :aria-label="$t('portal.accountCenter.editName')" @click="startEdit('name', user.name)"><BaseIcon name="edit" :size="13" /></button>
              </template>
              <span v-else class="account__editable account__editable--editing">
                <BaseInput v-model="editValue" /><FieldActions :busy="profileSubmitting" @save="saveField" @cancel="cancelEdit" />
              </span>
              <BaseTag :variant="user.emailVerified ? 'solid' : 'chip'">
                {{ user.emailVerified ? $t("portal.accountCenter.emailVerified") : $t("portal.accountCenter.emailPending") }}
              </BaseTag>
            </div>
            <div class="account__meta">
              <span class="account__editable" :class="{ 'account__unset': !user.college, 'account__editable--editing': editField === 'college' }">
                <template v-if="editField !== 'college'">
                  <span>{{ user.college || $t("portal.accountCenter.collegeNotSet") }}</span>
                  <button class="account__edit" type="button" :aria-label="$t('portal.accountCenter.editCollege')" @click="startEdit('college', user.college)"><BaseIcon name="edit" :size="13" /></button>
                </template>
                <template v-else><BaseInput v-model="editValue" /><FieldActions :busy="profileSubmitting" @save="saveField" @cancel="cancelEdit" /></template>
              </span>
              <span class="account__meta-separator">·</span>
              <span class="account__editable" :class="{ 'account__unset': !user.grade, 'account__editable--editing': editField === 'grade' }">
                <template v-if="editField !== 'grade'">
                  <span>{{ user.grade || $t("portal.accountCenter.gradeNotSet") }}</span>
                  <button class="account__edit" type="button" :aria-label="$t('portal.accountCenter.editGrade')" @click="startEdit('grade', user.grade)"><BaseIcon name="edit" :size="13" /></button>
                </template>
                <template v-else><BaseInput v-model="editValue" /><FieldActions :busy="profileSubmitting" @save="saveField" @cancel="cancelEdit" /></template>
              </span>
            </div>
            <div class="account__bio" :class="{ 'account__unset': !user.bio }">
              <template v-if="editField !== 'bio'">
                <span>{{ user.bio || $t("portal.accountCenter.bioNotSet") }}</span>
                <button class="account__edit" type="button" :aria-label="$t('portal.accountCenter.editBio')" @click="startEdit('bio', user.bio)"><BaseIcon name="edit" :size="13" /></button>
              </template>
              <template v-else><BaseTextarea v-model="editValue" :rows="3" /><FieldActions :busy="profileSubmitting" @save="saveField" @cancel="cancelEdit" /></template>
            </div>
          </div>
          <dl class="account__fields">
            <div>
              <dt>{{ $t("portal.accountCenter.studentId") }}</dt>
              <dd :class="{ 'account__unset': !user.studentId }">
                <template v-if="editField !== 'studentId'">
                  <span>{{ valueOrUnset(user.studentId) }}</span>
                  <button v-if="!user.studentId" class="account__edit" type="button" :aria-label="$t('portal.accountCenter.setStudentId')" @click="startEdit('studentId', '')"><BaseIcon name="edit" :size="13" /></button>
                </template>
                <template v-else><BaseInput v-model="editValue" /><FieldActions :busy="profileSubmitting" @save="saveField" @cancel="cancelEdit" /></template>
              </dd>
            </div>
            <div><dt>{{ $t("portal.accountCenter.email") }}</dt><dd :class="{ 'account__unset': !user.email }">{{ valueOrUnset(user.email) }}</dd></div>
            <div><dt>{{ $t("portal.accountCenter.phone") }}</dt><dd :class="{ 'account__unset': !user.phone }"><template v-if="editField !== 'phone'"><span>{{ valueOrUnset(user.phone) }}</span><button class="account__edit" type="button" :aria-label="$t('portal.accountCenter.editPhone')" @click="startEdit('phone', user.phone)"><BaseIcon name="edit" :size="13" /></button></template><template v-else><BaseInput v-model="editValue" /><FieldActions :busy="profileSubmitting" @save="saveField" @cancel="cancelEdit" /></template></dd></div>
            <div><dt>{{ $t("portal.accountCenter.joinedAt") }}</dt><dd :class="{ 'account__unset': !user.joinedAt }">{{ valueOrUnset(user.joinedAt) }}</dd></div>
          </dl>

        </BaseCard>

        <div v-if="stats" class="account__stats">
          <BaseCard
            v-for="s in statItems"
            :key="s.label"
            as="router-link"
            interactive
            :to="$loc({ name: s.route })"
            pad="md"
            radius="8px"
          >
            <p class="account__stat-num">{{ s.value }}</p>
            <p class="account__stat-label">{{ s.label }}</p>
          </BaseCard>
        </div>

        <div v-if="consoleEntries.length" class="account__links">
          <BaseButton
            v-for="entry in consoleEntries"
            :key="entry.key"
            variant="outline"
            @click="goConsole(entry.url)"
          >
            {{ $t(entry.key) }}
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, fetchAccountStats, getRole, updateProfileField } from "@shared/data/account.js";
import { consoleEntriesFor } from "@shared/navigation/console-entries.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const FieldActions = {
  name: "FieldActions",
  props: { busy: { type: Boolean, default: false } },
  render(h) {
    const button = (event, icon, label) => h("button", {
      class: ["account__field-action", `account__field-action--${event}`],
      attrs: { type: "button", disabled: this.busy, "aria-label": label },
      on: { click: () => this.$emit(event) },
    }, [h(BaseIcon, { props: { name: icon, size: 13 } })]);
    return h("span", { class: "account__field-actions" }, [
      button("save", "check", this.$t("portal.accountCenter.saveField")),
      button("cancel", "close", this.$t("portal.accountCenter.cancelEdit")),
    ]);
  },
};

export default {
  name: "AccountCenter",
  components: {
    HeadingSeparator,
    BaseCard,
    BaseTag,
    BaseButton,
    BaseIcon,
    BaseInput,
    BaseTextarea,
    BaseLoading,
    FieldActions,
  },
  data() {
    return {
      user: null,
      stats: null,
      loading: true,
      avatarBroken: false,
      editField: "",
      editValue: "",
      profileSubmitting: false,
      profileError: "",
    };
  },
  computed: {
    consoleEntries() {
      return consoleEntriesFor(getRole(), this.$route.params.locale);
    },
    statItems() {
      if (!this.stats) return [];
      return [
        { label: this.$t("portal.accountCenter.statRegistered"), value: this.stats.registeredActivities, route: this.$routes.workspace.projects.list },
        { label: this.$t("portal.accountCenter.statActive"), value: this.stats.activeProjects, route: this.$routes.workspace.projects.list },
        { label: this.$t("portal.accountCenter.statSubmitted"), value: this.stats.submittedResults, route: this.$routes.workspace.projects.list },
        { label: this.$t("portal.accountCenter.statNotifications"), value: this.stats.notifications, route: this.$routes.portal.notifications },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    startEdit(field, value) {
      this.editField = field;
      this.editValue = value || "";
      this.profileError = "";
    },
    cancelEdit() {
      if (this.profileSubmitting) return;
      this.editField = "";
      this.editValue = "";
      this.profileError = "";
    },
    async saveField() {
      if (!this.editField) return;
      this.profileSubmitting = true;
      this.profileError = "";
      try {
        this.user = await updateProfileField(this.editField, this.editValue);
        this.editField = "";
        this.editValue = "";
      } catch (e) {
        this.profileError = this.$notify(e.message || this.$t("portal.accountProfileEdit.saveFailed"));
      } finally {
        this.profileSubmitting = false;
      }
    },
    avatarInitial(name) {
      const chars = Array.from(String(name || "?").trim());
      return chars[chars.length - 1] || "?";
    },
    goProfilePage(name) {
      this.$router.push(this.$loc({ name }));
    },
    valueOrUnset(value) {
      return value || this.$t("portal.accountCenter.notSet");
    },
    goConsole(url) {
      window.location.assign(url);
    },
    async load() {
      this.loading = true;
      [this.user, this.stats] = await Promise.all([
        fetchCurrentUser(),
        fetchAccountStats(),
      ]);
      this.loading = false;
    },
  },
};
</script>

<style scoped>
.account {
  position: relative;
  min-height: 100%;
}
.account__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 4rem;
}
.account__title {
  font-weight: 700;
  font-size: clamp(1.9rem, 3.4vw, 2.6rem);
  margin-top: 0.6rem;
}
.account__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.account__profile {
  margin-top: 1.8rem;
  display: grid;
  grid-template-columns: auto 1fr;
  grid-template-areas: "avatar id" "fields fields";
  gap: 1.5rem 1.8rem;
}
.account__avatar {
  width: 4.6rem;
  height: 4.6rem;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 2rem;
  color: var(--pencil);
  background: color-mix(in srgb, var(--pencil) 18%, var(--surface));
  border: 1px solid color-mix(in srgb, var(--pencil) 32%, var(--border));
}
.account__avatar-wrap {
  position: relative;
  grid-area: avatar;
  width: 4.6rem;
  height: 4.6rem;
}
.account__avatar--img {
  object-fit: cover;
  border: 1px solid var(--border);
  background: var(--placeholder);
}
.account__id {
  grid-area: id;
  min-width: 0;
  max-width: 100%;
}
.account__name-row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.account__name {
  font-size: 1.5rem;
}
.account__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.3rem;
  margin-top: 0.4rem;
  font-size: 0.88rem;
  color: color-mix(in srgb, var(--ink) 72%, transparent);
}
.account__bio {
  margin-top: 0.6rem;
  font-size: 0.9rem;
  line-height: 1.6;
  color: color-mix(in srgb, var(--ink) 85%, transparent);
}
.account__meta,
.account__bio,
.account__fields dd {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.account__edit {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.35rem;
  height: 1.35rem;
  padding: 0;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: color-mix(in srgb, var(--pencil) 72%, var(--ink));
  cursor: pointer;
  opacity: 0.72;
  transition: color 0.18s ease, background-color 0.18s ease, opacity 0.18s ease,
    transform 0.16s ease;
}
.account__edit:hover,
.account__edit:focus-visible {
  color: var(--pencil);
  background: color-mix(in srgb, var(--pencil) 12%, transparent);
  opacity: 1;
  transform: scale(1.12) rotate(-5deg);
}
.account__edit:active {
  transform: scale(0.92);
}
.account__edit:focus-visible {
  outline: 2px solid color-mix(in srgb, var(--pencil) 45%, transparent);
  outline-offset: 1px;
}
.account__edit--avatar {
  position: absolute;
  right: -0.2rem;
  bottom: -0.2rem;
  width: 1.65rem;
  height: 1.65rem;
  color: var(--pencil);
  background: var(--surface);
  border: 1px solid var(--border);
  box-shadow: 0 2px 6px var(--shadow);
  opacity: 1;
}
.account__unset {
  color: color-mix(in srgb, var(--ink) 62%, transparent);
}
.account__fields {
  grid-area: fields;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 11rem), 1fr));
  gap: 1rem;
  padding-top: 1.35rem;
  border-top: 1px solid var(--border);
}
.account__editable,
.account__field-actions {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
}
.account__editable--editing {
  min-width: min(13rem, 100%);
}
.account__meta-separator {
  opacity: 0.45;
}
.account__editor-error {
  color: var(--danger);
  font-size: 0.82rem;
  margin-top: 0.4rem;
}
.account__field-actions ::v-deep .account__field-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.45rem;
  height: 1.45rem;
  padding: 0;
  border: 1px solid var(--border);
  border-radius: 999px;
  background: var(--surface);
  color: var(--pencil);
  cursor: pointer;
}
.account__field-actions ::v-deep .account__field-action--cancel {
  color: var(--danger);
}
.account__field-actions ::v-deep .account__field-action:disabled {
  cursor: default;
  opacity: 0.5;
}
.account__fields dt {
  font-size: 0.7rem;
  letter-spacing: 0.1em;
  opacity: 0.55;
}
.account__fields dd {
  font-size: 0.95rem;
  margin-top: 0.2rem;
}
.account__stats {
  margin-top: 1.25rem;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1.2rem;
}
.account__stat-num {
  font-weight: 700;
  font-size: 1.8rem;
  color: var(--pencil);
}
.account__stat-label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.2rem;
}
.account__links {
  margin-top: 1.5rem;
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
}
@media (max-width: 52rem) {
  .account__stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 36rem) {
  .account__main {
    padding: var(--page-content-top) 1.1rem 3rem;
  }
  .account__profile {
    padding: 1.25rem !important;
    grid-template-columns: minmax(0, 1fr);
    grid-template-areas: "avatar" "id" "fields";
    justify-items: start;
  }
  .account__editable {
    max-width: 100%;
  }
  .account__stats {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
