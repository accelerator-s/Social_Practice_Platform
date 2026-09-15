<template>
  <div class="edit">
    <main class="edit__main">
      <BaseBackLink v-if="isCreate" class="edit__back" :to="$loc(backRoute)">
        {{ $t("portal.myProjectEdit.backToList") }}
      </BaseBackLink>
      <!-- 编辑模式返回前先自动保存，走按钮而非直接跳转。 -->
      <BaseBackLink v-else class="edit__back" @click="onBack">
        {{ $t("portal.myProjectEdit.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!isCreate && !project && error" :text="error" icon="alert" />

      <BaseEmpty v-else-if="!isCreate && !project" :text="$t('portal.myProjectEdit.notFound')" icon="alert" />

      <BaseEmpty v-else-if="!canEdit" :text="$t('portal.myProjectEdit.noPermission')" icon="alert" />

      <template v-else>
        <h1 class="edit__title">
          {{ $t(isCreate ? "portal.myProjectEdit.createCaption" : "portal.myProjectEdit.caption") }}
        </h1>

        <!-- 驳回意见是业务数据，直接展示给负责人以便修改后再送审。 -->
        <p v-if="rejectedNote" class="edit__rejected">
          {{ $t("portal.myProjectEdit.rejectedNote", { note: rejectedNote }) }}
        </p>

        <p class="edit__hint">{{ $t("portal.myProjectEdit.workflowHint") }}</p>
        <div class="edit__actions">
          <BaseButton variant="outline" :loading="saving" :disabled="submitting || imageUploading" @click="isCreate ? onCreate() : autoSave()">
            {{ $t("portal.myProjectEdit.saveDraft") }}
          </BaseButton>
          <span class="edit__save-status" role="status">{{ $t(dirty ? "portal.myProjectEdit.unsaved" : "portal.myProjectEdit.saved") }}</span>
        </div>
        <ol class="edit__steps">
          <li
            v-for="(s, i) in steps"
            :key="s.value"
            class="edit__step"
            :class="{ 'is-active': i === stepIndex, 'is-done': stepComplete[i] }"
          >
            <button type="button" class="edit__step-main" :disabled="busy" :aria-current="i === stepIndex ? 'step' : null" @click="goStep(i)">
              <span class="edit__step-circle">
                <BaseIcon v-if="stepComplete[i]" name="check" :size="14" />
                <template v-else>{{ i + 1 }}</template>
              </span>
              <span v-if="stepComplete[i]" class="edit__step-num">{{ i + 1 }}</span>
              <span class="edit__step-label">{{ s.label }}</span>
            </button>
            <span class="edit__step-line" aria-hidden="true"></span>
          </li>
        </ol>

        <fieldset class="edit__panel" :disabled="busy">
          <BasicInfoForm
            v-show="step === 'basic'"
            :value="form"
            :errors="fieldErrors"
            :is-create="isCreate"
            @input="onPatch"
          />
          <template>
            <ContentForm
              v-show="step === 'content'"
              :value="form"
              :errors="fieldErrors"
              :project-id="project && project.id"
              @uploading="imageUploading = $event"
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
              :locations="form.locations"
              :error="fieldErrors.schedule"
              @input="onPatch({ schedule: $event })"
            />
          </template>
        </fieldset>

        <p v-if="error" class="edit__err">{{ error }}</p>



        <template>
          <div class="edit__nav">
            <div class="edit__nav-side">
              <BaseButton
                v-if="stepIndex > 0"
                variant="outline"
                size="sm"
                :disabled="busy"
                @click="goStep(stepIndex - 1)"
              >
                {{ $t("portal.myProjectEdit.prev") }}
              </BaseButton>
            </div>
            <div class="edit__nav-side edit__nav-side--end">
              <BaseButton
                v-if="stepIndex < steps.length - 1"
                variant="outline"
                size="sm"
                :disabled="busy"
                @click="goStep(stepIndex + 1)"
              >
                {{ $t("portal.myProjectEdit.next") }}
              </BaseButton>
              <BaseButton
                v-else-if="!isCreate"
                class="edit__submit-button"
                size="sm"
                :loading="submitting"
                :disabled="saving || imageUploading"
                @click="onSubmitForReview"
              >
                {{ $t("portal.myProjectEdit.submit") }}
              </BaseButton>
            </div>
          </div>
        </template>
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
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import { completeSteps } from "../../components/my-projects/declare/declaration-validation.js";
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
const DEFAULT_SCHOOL = "上海交通大学";

function emptyForm() {
  return {
    name: "",
    category: 0,
    categoryName: "",
    school: DEFAULT_SCHOOL,
    cover: "",
    coverFile: null,
    locations: [],
    summary: "",
    content: "",
    outcomesPlan: [],
    schedule: [],
  };
}

export default {
  name: "MyProjectEdit",
  components: {
    BaseBackLink,
    BaseButton,
    BaseEmpty,
    BaseIcon,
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
      error: "",
      imageUploading: false,
      revision: 0,
      savedRevision: 0,
    };
  },
  computed: {
    dirty() { return this.revision !== this.savedRevision; },
    busy() { return this.saving || this.submitting || this.imageUploading; },
    stepComplete() { return completeSteps(this.form); },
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
  beforeRouteLeave(to, from, next) { next(this.canLeave()); },
  beforeRouteUpdate(to, from, next) {
    next(to.params.projectId === from.params.projectId && to.name === from.name ? true : this.canLeave());
  },
  mounted() { window.addEventListener("beforeunload", this.onBeforeUnload); },
  beforeDestroy() { window.removeEventListener("beforeunload", this.onBeforeUnload); },
  created() {
    this.load();
  },
  watch: {
    // /new 与 /:projectId/edit 复用同一组件实例，路由切换不会重跑 created，
    // 创建后跳编辑页需在此重置状态并重新加载。
    $route(to, from) {
      if (to.name === from.name && to.params.projectId === from.params.projectId) {
        this.applyStepQuery();
        return;
      }
      this.revision = 0;
      this.savedRevision = 0;
      this.project = null;
      this.form = emptyForm();
      this.stepIndex = 0;
      this.fieldErrors = {};
      this.error = "";
      this.load();
    },
  },
  methods: {
    canLeave() {
      if (this.busy) return false;
      return !this.dirty || window.confirm(this.$t("portal.myProjectEdit.leaveConfirm"));
    },
    onBeforeUnload(event) {
      if (!this.dirty && !this.busy) return;
      event.preventDefault();
      event.returnValue = "";
    },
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
            categoryName: p.categoryName || "",
            school: p.school || "",
            cover: p.cover || "",
            coverFile: null,
            locations: (p.locations || []).map((l) => ({ ...l })),
            summary: p.summary || "",
            content: p.content || "",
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
      this.revision += 1;
      let next = partial;
      if (Array.isArray(partial.locations) && partial.locations !== this.form.locations) {
        const schedule = this.remapScheduleSeqs(this.form.locations, partial.locations);
        if (schedule) next = { ...partial, schedule };
      }
      this.form = { ...this.form, ...next };
    },
    // 地点增删后按对象引用重建「老下标 -> 新下标」映射，行程里失效的引用直接剔除。
    remapScheduleSeqs(oldList, newList) {
      const map = new Map();
      (oldList || []).forEach((loc, i) => {
        const j = newList.indexOf(loc);
        if (j >= 0) map.set(i, j);
      });
      let changed = false;
      const schedule = (this.form.schedule || []).map((row) => {
        const seqs = Array.isArray(row.locations) ? row.locations : [];
        const remapped = seqs
          .map((s) => (map.has(s) ? map.get(s) : -1))
          .filter((s) => s >= 0);
        if (remapped.length === seqs.length && remapped.every((v, k) => v === seqs[k])) {
          return row;
        }
        changed = true;
        return { ...row, locations: remapped };
      });
      return changed ? schedule : null;
    },
    // 切步即保存：保存失败留在原步并显示错误，表单数据仍在内存不丢。
    async goStep(i) {
      if (i < 0 || i >= this.steps.length || i === this.stepIndex) return;
      if (this.busy) return;
      if (!(await this.autoSave())) return;
      this.stepIndex = i;
    },
    async autoSave() {
      if (this.busy) return false;
      if (this.isCreate || !this.project || !this.canEdit) return true;
      if (!this.validateBasic()) { this.stepIndex = 0; return false; }
      this.saving = true;
      this.error = "";
      try {
        await this.saveSnapshot();
        return true;
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.saveFailed");
        return false;
      } finally {
        this.saving = false;
      }
    },
    async onBack() {
      if (!(await this.autoSave())) return;
      this.$router.push(this.$loc(this.backRoute));
    },
    validateBasic() {
      const errors = {};
      if (!String(this.form.name || "").trim()) {
        errors.name = this.$t("portal.myProjectEdit.nameRequired");
      }
      if (Number(this.form.category) === 9 && !String(this.form.categoryName || "").trim()) {
        errors.category = this.$t("portal.myProjectEdit.customCategoryRequired");
      }
      this.fieldErrors = errors;
      return Object.keys(errors).length === 0;
    },
    incompleteStepIndex() {
      return this.stepComplete.findIndex((complete) => !complete);
    },
    async onCreate() {
      if (this.busy) return;
      if (!this.validateBasic()) { this.stepIndex = 0; return; }
      this.saving = true;
      this.error = "";
      try {
        const revision = this.revision;
        const created = await createProject({ ...this.form, school: DEFAULT_SCHOOL });
        this.savedRevision = revision;
        this.saving = false;
        await this.$router.push(
          this.$loc({
            name: this.$routes.workspace.projects.edit,
            params: { projectId: created.id },
            query: { step: this.step },
          })
        );
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.saveFailed");
      } finally {
        this.saving = false;
      }
    },
    async saveSnapshot() {
      const revision = this.revision;
      const coverFile = this.form.coverFile;
      this.project = await saveMyProject({ id: this.project.id, ...this.form });
      this.savedRevision = revision;
      this.form = {
        ...this.form,
        cover: this.project.cover || "",
        coverFile: this.form.coverFile === coverFile ? null : this.form.coverFile,
      };
      return this.project;
    },
    async onSubmitForReview() {
      if (this.busy) return;
      const missing = this.incompleteStepIndex();
      if (missing >= 0) {
        this.stepIndex = missing;
        if (missing === 0) this.validateBasic();
        if (missing === 1) this.fieldErrors = { summary: !this.form.summary.trim() ? this.$t("portal.myProjectEdit.requiredField") : "", content: !this.form.content.trim() ? this.$t("portal.myProjectEdit.requiredField") : "" };
        if (missing === 2) this.fieldErrors = { outcomesPlan: this.$t("portal.myProjectEdit.requiredField") };
        if (missing === 3) this.fieldErrors = { schedule: this.$t("portal.myProjectEdit.scheduleIncomplete") };
        this.$nextTick(() => this.$el.querySelector(".edit__panel")?.scrollIntoView({ block: "start" }));
        if (missing === 0 && (!Array.isArray(this.form.locations) || this.form.locations.length === 0)) {
          this.fieldErrors = { location: this.$t("portal.myProjectEdit.locationRequired") };
        } else if (missing === 0 && Number(this.form.category) === 9 && !String(this.form.categoryName || "").trim()) {
          this.fieldErrors = { category: this.$t("portal.myProjectEdit.customCategoryRequired") };
        }
        this.error = this.$t("portal.myProjectEdit.incompleteStep", {
          step: this.steps[missing].label,
        });
        return;
      }
      this.submitting = true;
      this.error = "";
      try {
        await this.saveSnapshot();
        await submitProject(this.project.id);
        this.submitting = false;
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
  padding: var(--page-content-top) 2rem 4rem;
}

.edit__title {
  margin: 0;
  font-size: 1.7rem;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: var(--ink);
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
  display: flex;
  align-items: center;
  list-style: none;
  margin-top: 2rem;
  padding: 0 0 1rem;
}
.edit__step {
  flex: 1;
  display: flex;
  align-items: center;
  min-width: 0;
}
.edit__step-main {
  border: 0;
  background: transparent;
  padding: 0.4rem 0;
  text-align: left;
  position: relative;
  display: flex;
  align-items: center;
  gap: 0.55rem;
  cursor: pointer;
  white-space: normal;
}
.edit__step-main:hover .edit__step-circle {
  border-color: var(--pencil);
  color: var(--pencil);
}
.edit__step.is-active .edit__step-main:hover .edit__step-circle {
  color: var(--on-accent);
}
.edit__step-main:hover .edit__step-label {
  color: var(--pencil);
}
/* 当前步骤的下划线与完成状态分开显示。 */
.edit__step.is-active .edit__step-main::after {
  content: "";
  position: absolute;
  left: 0;
  right: -1.4rem;
  bottom: -0.85rem;
  height: 4px;
  border-radius: 999px;
  background: var(--pencil);
}
.edit__step-circle {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.9rem;
  height: 1.9rem;
  border-radius: 999px;
  border: 1.5px solid var(--border);
  font-size: 0.85rem;
  color: var(--ink-secondary);
  transition: background 0.2s, border-color 0.2s, color 0.2s;
}
.edit__step.is-done .edit__step-circle {
  border-color: var(--pencil);
  color: var(--pencil);
}
.edit__step.is-active .edit__step-circle {
  background: var(--pencil);
  border-color: var(--pencil);
  color: var(--on-accent);
}
.edit__step-num {
  font-size: 0.95rem;
  color: var(--ink);
}
.edit__step-label {
  font-size: 0.95rem;
  line-height: 1.35;
  color: var(--ink-secondary);
}
.edit__step.is-done .edit__step-label,
.edit__step.is-active .edit__step-label {
  color: var(--ink);
}
.edit__step-line {
  flex: 1;
  height: 1.5px;
  margin: 0 0.9rem;
  background: var(--border);
  min-width: 1rem;
}
.edit__step.is-done .edit__step-line {
  background: var(--pencil);
}
.edit__hint { margin-top: 0.8rem; color: var(--ink-secondary); line-height: 1.7; }
.edit__save-status { color: var(--ink-secondary); font-size: 0.875rem; align-self: center; }
.edit__panel {
  min-width: 0;
  margin-top: 1.4rem;
  padding: 1.8rem 2rem 2rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 1rem;
  box-shadow: 0 10px 28px color-mix(in srgb, var(--ink) 7%, transparent);
}
.edit__err {
  margin-top: 1rem;
  font-size: 0.85rem;
  color: var(--danger);
}
.edit__actions {
  position: sticky;
  top: 4rem;
  z-index: 3;
  padding: 0.65rem 0;
  background: var(--paper);
  display: flex;
  gap: 0.8rem;
  margin-top: 1.4rem;
}
/* 与「上一步」outline 小号按钮取齐：补上 solid 小号少掉的竖向内边距，宽度对齐三字按钮。 */
.edit__nav .edit__submit-button.base-btn--sm {
  min-width: 4.7rem;
  padding-block: 0.45rem;
}
.edit__nav {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  margin-top: 2rem;
}
.edit__nav-side {
  flex: 1;
  display: flex;
  min-width: 0;
}
.edit__nav-side--end {
  justify-content: flex-end;
}
@media (max-width: 48rem) {
  .edit__steps {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0.9rem 0.8rem;
    padding-bottom: 0.4rem;
  }
  .edit__step-line {
    display: none;
  }
  .edit__step.is-active .edit__step-main::after {
    right: 0;
    bottom: -0.45rem;
    height: 3px;
  }
}
@media (max-width: 36rem) {
  .edit__main {
    padding: var(--page-content-top) 1.1rem 3rem;
  }
  .edit__panel {
    padding: 1.2rem 1rem 1.4rem;
  }
  .edit__actions {
    align-items: stretch;
    flex-direction: column;
  }
  .edit__nav {
    flex-direction: column-reverse;
    align-items: stretch;
  }
  .edit__nav-side >>> .base-btn {
    width: 100%;
  }
}
@media (max-width: 20rem) {
  .edit__steps { grid-template-columns: 1fr; }
}
</style>
