<template>
  <div class="edit">
    <main class="edit__main">
      <router-link
        class="edit__back"
        :to="$loc(backRoute)"
      >
        {{ $t(isCreate ? "portal.myProjectEdit.backToList" : "portal.myProjectEdit.back") }}
      </router-link>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!isCreate && !project" :text="$t('portal.myProjectEdit.notFound')" icon="alert" />

      <BaseEmpty
        v-else-if="!canEdit"
        :text="$t('portal.myProjectEdit.noPermission')"
        icon="alert"
      />

      <template v-else>
        <HeadingSeparator
          class="edit__eyebrow"
          :caption="$t(isCreate ? 'portal.myProjectEdit.createCaption' : 'portal.myProjectEdit.caption')"
        />

        <ol v-if="!isCreate" class="edit__steps">
          <li
            v-for="(s, i) in steps"
            :key="s.value"
            class="edit__step"
            :class="{ 'is-active': i === stepIndex, 'is-done': i < stepIndex }"
            @click="stepIndex = i"
          >
            <span class="edit__step-num">{{ i + 1 }}</span>
            <span class="edit__step-label">{{ s.label }}</span>
          </li>
        </ol>

        <section class="edit__panel">
          <!-- 步骤 1：简介 -->
          <BaseForm
            v-show="step === 'intro'"
            ref="form"
            :model="form"
            :rules="rules"
            @submit="onSave"
          >
            <BaseFormItem :label="$t('portal.myProjectEdit.name')" name="name" required for-id="edit-name">
              <BaseInput id="edit-name" v-model="form.name" :invalid="invalid('name')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.myProjectEdit.summary')" name="summary" required for-id="edit-summary">
              <BaseTextarea id="edit-summary" v-model="form.summary" :rows="4" :invalid="invalid('summary')" />
            </BaseFormItem>
            <BaseFormItem :label="$t('portal.myProjectEdit.location')" name="location">
              <p class="edit__field-hint">{{ $t("portal.myProjectEdit.locationHint") }}</p>
              <LocationPicker
                :centroid="form.centroid"
                :province="form.province"
                @change="onLocationChange"
              />
            </BaseFormItem>
            <p v-if="saved" class="edit__ok">{{ $t("portal.myProjectEdit.saved") }}</p>
            <p v-if="error" class="edit__err">{{ error }}</p>
            <BaseButton type="submit" :loading="saving">
              {{ $t(isCreate ? "portal.myProjectEdit.create" : "portal.myProjectEdit.saveIntro") }}
            </BaseButton>
          </BaseForm>

          <MembersPanel v-if="!isCreate" v-show="step === 'members'" :members="project.members" :can-manage="false" />

          <!-- 步骤 3：预期成果 -->
          <OutcomesPanel v-if="!isCreate" v-show="step === 'outcomes'" :outcomes="project.outcomes" :can-manage="false" />

          <!-- 步骤 4：行程 -->
          <SchedulePanel v-if="!isCreate" v-show="step === 'schedule'" :schedule="project.schedule" />
        </section>

        <div v-if="!isCreate" class="edit__nav">
          <BaseButton variant="outline" size="sm" :disabled="stepIndex === 0" @click="prev">
            {{ $t("portal.myProjectEdit.prev") }}
          </BaseButton>
          <BaseButton variant="outline" size="sm" :disabled="stepIndex === steps.length - 1" @click="next">
            {{ $t("portal.myProjectEdit.next") }}
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { createProject, fetchMyProject, saveMyProject } from "@shared/data/my-projects.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import { required } from "@shared/components/ui/form/validators.js";
import MembersPanel from "../../components/my-projects/manage/MembersPanel.vue";
import OutcomesPanel from "../../components/my-projects/manage/OutcomesPanel.vue";
import SchedulePanel from "../../components/my-projects/manage/SchedulePanel.vue";
import LocationPicker from "../../components/my-projects/manage/LocationPicker.vue";

const STEPS = [
  { labelKey: "portal.myProjectEdit.stepIntro", value: "intro" },
  { labelKey: "portal.myProjectEdit.stepMembers", value: "members" },
  { labelKey: "portal.myProjectEdit.stepOutcomes", value: "outcomes" },
  { labelKey: "portal.myProjectEdit.stepSchedule", value: "schedule" },
];

export default {
  name: "MyProjectEdit",
  components: {
    HeadingSeparator,
    BaseForm,
    BaseFormItem,
    BaseInput,
    BaseTextarea,
    BaseButton,
    BaseEmpty,
    BaseLoading,
    MembersPanel,
    OutcomesPanel,
    SchedulePanel,
    LocationPicker,
  },
  data() {
    return {
      project: null,
      loading: true,
      stepIndex: 0,
      form: { name: "", summary: "", centroid: null, province: "" },
      rules: { name: [required()], summary: [required()] },
      saving: false,
      saved: false,
      error: "",
    };
  },
  computed: {
    isCreate() {
      return this.$route.name === this.$routes.workspace.projects.create;
    },
    backRoute() {
      if (this.isCreate) return { name: this.$routes.workspace.projects.list };
      return {
        name: this.$routes.workspace.projects.detail,
        params: { projectId: this.$route.params.projectId },
      };
    },
    steps() {
      return STEPS.map((s) => ({ value: s.value, label: this.$t(s.labelKey) }));
    },
    step() {
      return this.steps[this.stepIndex].value;
    },
    canEdit() {
      return this.isCreate || (!!this.project && this.project.memberRole === "owner");
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      if (this.isCreate) {
        this.loading = false;
        return;
      }
      this.project = await fetchMyProject(this.$route.params.projectId);
      if (this.project) {
        this.form.name = this.project.name;
        this.form.summary = this.project.summary;
        this.form.centroid = this.project.centroid || null;
        this.form.province = this.project.province || "";
      }
      this.loading = false;
    },
    onLocationChange(loc) {
      this.form.centroid = loc.centroid;
      this.form.province = loc.province;
    },
    invalid(field) {
      return !!this.$refs.form && !!this.$refs.form.errors[field];
    },
    prev() {
      if (this.stepIndex > 0) this.stepIndex -= 1;
    },
    next() {
      if (this.stepIndex < this.steps.length - 1) this.stepIndex += 1;
    },
    async onSave() {
      this.saving = true;
      this.saved = false;
      this.error = "";
      try {
        if (this.isCreate) {
          const created = await createProject(this.form);
          await this.$router.push(
            this.$loc({
              name: this.$routes.workspace.projects.detail,
              params: { projectId: created.id },
            })
          );
          return;
        }
        await saveMyProject({ id: this.project.id, ...this.form });
        this.saved = true;
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.saveFailed");
      } finally {
        this.saving = false;
      }
    },
  },
};
</script>

<style scoped>
.edit {
  position: relative;
  min-height: 100%;
}
.edit__main {
  position: relative;
  z-index: 1;
  max-width: 44rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
}
.edit__back {
  display: block;
  width: max-content;
  font-size: 1rem;
  opacity: 0.7;
  margin-bottom: 0.8rem;
}
.edit__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.edit__eyebrow >>> .small-heading {
  font-size: 1rem;
  letter-spacing: 0.14em;
}
.edit__steps {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem 1.4rem;
  list-style: none;
  margin-top: 1.6rem;
  padding-bottom: 1.2rem;
  border-bottom: 1px solid var(--border);
}
.edit__step {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  opacity: 0.55;
  transition: opacity 0.2s;
}
.edit__step.is-active,
.edit__step.is-done {
  opacity: 1;
}
.edit__step-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.6rem;
  height: 1.6rem;
  border-radius: 999px;
  border: 1px solid var(--pencil);
  font-size: 0.8rem;
  color: var(--pencil);
}
.edit__step.is-active .edit__step-num {
  background: var(--pencil);
  color: var(--on-accent);
}
.edit__step-label {
  font-size: 0.9rem;
}
.edit__panel {
  margin-top: 1.6rem;
}
.edit__field-hint {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-bottom: 0.6rem;
  line-height: 1.5;
}
.edit__ok {
  font-size: 0.85rem;
  color: var(--ok);
}
.edit__err {
  font-size: 0.85rem;
  color: var(--danger);
}
.edit__nav {
  display: flex;
  justify-content: space-between;
  gap: 0.8rem;
  margin-top: 2rem;
}
@media (prefers-reduced-motion: reduce) {
  .edit__step {
    transition: none;
  }
}
</style>
