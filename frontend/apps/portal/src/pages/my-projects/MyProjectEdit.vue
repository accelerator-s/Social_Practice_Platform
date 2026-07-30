<template>
  <div class="edit">
    <main class="edit__main">
      <BaseBackLink class="edit__back" :to="$loc(backRoute)">
        {{ $t(isCreate ? "portal.myProjectEdit.backToList" : "portal.myProjectEdit.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!isCreate && !project && error" :text="error" icon="alert" />

      <BaseEmpty v-else-if="!isCreate && !project" :text="$t('portal.myProjectEdit.notFound')" icon="alert" />

      <BaseEmpty v-else-if="!canEdit" :text="$t('portal.myProjectEdit.noPermission')" icon="alert" />

      <template v-else>
        <HeadingSeparator
          class="edit__eyebrow"
          :caption="$t(isCreate ? 'portal.myProjectEdit.createCaption' : 'portal.myProjectEdit.caption')"
        />

        <!-- 驳回意见是业务数据，直接展示给负责人以便修改后再送审。 -->
        <p v-if="rejectedNote" class="edit__rejected">
          {{ $t("portal.myProjectEdit.rejectedNote", { note: rejectedNote }) }}
        </p>

        <ol v-if="!isCreate" class="edit__steps">
          <li
            v-for="(s, i) in steps"
            :key="s.value"
            class="edit__step"
            :class="{ 'is-active': i === stepIndex, 'is-done': i < stepIndex }"
            @click="goStep(i)"
          >
            <span class="edit__step-num">{{ i + 1 }}</span>
            <span class="edit__step-label">{{ s.label }}</span>
          </li>
        </ol>

        <section class="edit__panel">
          <BasicInfoForm
            v-show="step === 'basic'"
            :value="form"
            :errors="fieldErrors"
            @input="onPatch"
          />
          <template v-if="!isCreate">
            <ContentForm
              v-show="step === 'content'"
              :value="form"
              :errors="fieldErrors"
              @input="onPatch"
            />
            <OutcomesPlanForm
              v-show="step === 'outcomesPlan'"
              :value="form.outcomesPlan"
              :error="fieldErrors.outcomesPlan"
              @input="onPatch({ outcomesPlan: $event })"
            />
            <ScheduleForm
              v-show="step === 'schedule'"
              :value="form.schedule"
              :error="fieldErrors.schedule"
              @input="onPatch({ schedule: $event })"
            />
          </template>
        </section>

        <p v-if="saved" class="edit__ok">{{ $t("portal.myProjectEdit.saved") }}</p>
        <p v-if="error" class="edit__err">{{ error }}</p>

        <div class="edit__actions">
          <BaseButton v-if="isCreate" :loading="saving" @click="onCreate">
            {{ $t("portal.myProjectEdit.create") }}
          </BaseButton>
          <template v-else>
            <BaseButton :loading="saving" @click="onSaveStep">
              {{ $t("portal.myProjectEdit.saveStep") }}
            </BaseButton>
            <BaseButton
              v-if="step === 'schedule'"
              variant="outline"
              :loading="submitting"
              @click="onSubmitForReview"
            >
              {{ $t("portal.myProjectEdit.saveAndSubmit") }}
            </BaseButton>
          </template>
        </div>

        <div v-if="!isCreate" class="edit__nav">
          <BaseButton variant="outline" size="sm" :disabled="stepIndex === 0" @click="goStep(stepIndex - 1)">
            {{ $t("portal.myProjectEdit.prev") }}
          </BaseButton>
          <BaseButton
            variant="outline"
            size="sm"
            :disabled="stepIndex === steps.length - 1"
            @click="goStep(stepIndex + 1)"
          >
            {{ $t("portal.myProjectEdit.next") }}
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import {
  createProject,
  fetchMyProject,
  saveMyProject,
  submitProject,
} from "@shared/data/my-projects.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BasicInfoForm from "../../components/my-projects/declare/BasicInfoForm.vue";
import ContentForm from "../../components/my-projects/declare/ContentForm.vue";
import OutcomesPlanForm from "../../components/my-projects/declare/OutcomesPlanForm.vue";
import ScheduleForm from "../../components/my-projects/declare/ScheduleForm.vue";

const STEPS = [
  { labelKey: "portal.myProjectEdit.stepBasic", value: "basic" },
  { labelKey: "portal.myProjectEdit.stepContent", value: "content" },
  { labelKey: "portal.myProjectEdit.stepOutcomesPlan", value: "outcomesPlan" },
  { labelKey: "portal.myProjectEdit.stepSchedule", value: "schedule" },
];

const EDITABLE_STATUS = ["draft", "rejected"];

function emptyForm() {
  return {
    name: "",
    category: 0,
    school: "",
    cover: "",
    coverFile: null,
    centroid: null,
    province: "",
    adcode: null,
    city: "",
    cityAdcode: null,
    summary: "",
    content: [],
    outcomesPlan: [],
    schedule: [],
  };
}

export default {
  name: "MyProjectEdit",
  components: {
    HeadingSeparator,
    BaseBackLink,
    BaseButton,
    BaseEmpty,
    BaseLoading,
    BasicInfoForm,
    ContentForm,
    OutcomesPlanForm,
    ScheduleForm,
  },
  data() {
    return {
      project: null,
      loading: true,
      stepIndex: 0,
      form: emptyForm(),
      fieldErrors: {},
      saving: false,
      submitting: false,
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
      if (this.isCreate) return true;
      return (
        !!this.project &&
        this.project.memberRole === "owner" &&
        EDITABLE_STATUS.includes(this.project.reviewStatus)
      );
    },
    rejectedNote() {
      if (this.isCreate || !this.project) return "";
      return this.project.reviewStatus === "rejected" ? this.project.reviewNote || "" : "";
    },
  },
  created() {
    this.load();
  },
  watch: {
    // /new 与 /:projectId/edit 复用同一组件实例，路由切换不会重跑 created，
    // 创建后跳编辑页需在此重置状态并重新加载。
    $route() {
      this.project = null;
      this.form = emptyForm();
      this.stepIndex = 0;
      this.fieldErrors = {};
      this.saved = false;
      this.error = "";
      this.load();
    },
  },
  methods: {
    async load() {
      this.loading = true;
      this.error = "";
      if (this.isCreate) {
        this.loading = false;
        return;
      }
      try {
        this.project = await fetchMyProject(this.$route.params.projectId);
        if (this.project) {
          const p = this.project;
          this.form = {
            name: p.name || "",
            category: p.category == null ? 0 : p.category,
            school: p.school || "",
            cover: p.cover || "",
            coverFile: null,
            centroid: p.centroid || null,
            province: p.province || "",
            adcode: p.adcode == null ? null : p.adcode,
            city: p.city || "",
            cityAdcode: p.cityAdcode == null ? null : p.cityAdcode,
            summary: p.summary || "",
            content: (p.content || []).map((b) => ({ ...b })),
            outcomesPlan: (p.outcomesPlan || []).slice(),
            schedule: (p.schedule || []).map((s) => ({ ...s })),
          };
          this.applyStepQuery();
        }
      } catch (e) {
        this.project = null;
        this.error = e.message || this.$t("portal.myProjectEdit.loadFailed");
      } finally {
        this.loading = false;
      }
    },
    // 创建后跳编辑页带 step 参数，直接落在下一步继续填写。
    applyStepQuery() {
      const target = this.$route.query.step;
      if (!target) return;
      const idx = this.steps.findIndex((s) => s.value === target);
      if (idx >= 0) this.stepIndex = idx;
    },
    onPatch(partial) {
      this.form = { ...this.form, ...partial };
    },
    goStep(i) {
      if (i < 0 || i >= this.steps.length) return;
      this.stepIndex = i;
      this.saved = false;
      this.error = "";
      this.fieldErrors = {};
    },
    validateBasic() {
      const errors = {};
      if (!String(this.form.name || "").trim()) {
        errors.name = this.$t("portal.myProjectEdit.nameRequired");
      }
      this.fieldErrors = errors;
      return Object.keys(errors).length === 0;
    },
    // 与后端 submit 完整性口径一致，返回首个未完成步骤的下标，-1 表示齐全。
    incompleteStepIndex() {
      const f = this.form;
      if (!String(f.name || "").trim()) {
        return 0;
      }
      if (!f.province || !Array.isArray(f.centroid) || f.centroid.length !== 2) {
        return 0;
      }
      if (!String(f.summary || "").trim() || !f.content.length) return 1;
      if (!f.outcomesPlan.some((s) => String(s || "").trim())) return 2;
      if (!f.schedule.some((s) => String(s.phase || "").trim() && s.date)) return 3;
      return -1;
    },
    async onCreate() {
      if (!this.validateBasic()) return;
      this.saving = true;
      this.error = "";
      try {
        const created = await createProject({ ...this.form });
        await this.$router.push(
          this.$loc({
            name: this.$routes.workspace.projects.edit,
            params: { projectId: created.id },
            query: { step: "content" },
          })
        );
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.saveFailed");
      } finally {
        this.saving = false;
      }
    },
    async saveSnapshot() {
      this.project = await saveMyProject({ id: this.project.id, ...this.form });
      this.form = {
        ...this.form,
        cover: this.project.cover || "",
        coverFile: null,
      };
      return this.project;
    },
    async onSaveStep() {
      if (this.step === "basic" && !this.validateBasic()) return;
      this.saving = true;
      this.saved = false;
      this.error = "";
      try {
        await this.saveSnapshot();
        this.saved = true;
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.saveFailed");
      } finally {
        this.saving = false;
      }
    },
    async onSubmitForReview() {
      const missing = this.incompleteStepIndex();
      if (missing >= 0) {
        this.goStep(missing);
        if (missing === 0 && (!this.form.province || !Array.isArray(this.form.centroid) || this.form.centroid.length !== 2)) {
          this.fieldErrors = { location: this.$t("portal.myProjectEdit.locationRequired") };
        }
        this.error = this.$t("portal.myProjectEdit.incompleteStep", {
          step: this.steps[missing].label,
        });
        return;
      }
      this.submitting = true;
      this.saved = false;
      this.error = "";
      try {
        await this.saveSnapshot();
        await submitProject(this.project.id);
        await this.$router.push(
          this.$loc({
            name: this.$routes.workspace.projects.detail,
            params: { projectId: this.project.id },
          })
        );
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.submitFailed");
      } finally {
        this.submitting = false;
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
  max-width: 52rem;
  margin: 0 auto;
  padding: 4.5rem 2rem 4rem;
}
.edit__back {
  margin-bottom: 0.8rem;
}
.edit__eyebrow >>> .small-heading {
  font-size: 1rem;
  letter-spacing: 0.14em;
}
.edit__rejected {
  margin-top: 1.2rem;
  padding: 0.7rem 0.9rem;
  border: 1px solid var(--danger);
  border-radius: var(--radius-sm);
  font-size: 0.85rem;
  color: var(--danger);
  line-height: 1.6;
}
.edit__steps {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0.75rem;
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
  min-width: 0;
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
  line-height: 1.35;
}
.edit__panel {
  margin-top: 1.6rem;
}
.edit__ok {
  margin-top: 1rem;
  font-size: 0.85rem;
  color: var(--ok);
}
.edit__err {
  margin-top: 1rem;
  font-size: 0.85rem;
  color: var(--danger);
}
.edit__actions {
  display: flex;
  gap: 0.8rem;
  margin-top: 1.4rem;
}
.edit__nav {
  display: flex;
  justify-content: space-between;
  gap: 0.8rem;
  margin-top: 2rem;
}
@media (max-width: 48rem) {
  .edit__steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 36rem) {
  .edit__main {
    padding: 4rem 1.1rem 3rem;
  }
  .edit__steps {
    gap: 0.65rem 0.8rem;
  }
  .edit__actions {
    align-items: stretch;
    flex-direction: column;
  }
}
@media (prefers-reduced-motion: reduce) {
  .edit__step {
    transition: none;
  }
}
</style>
