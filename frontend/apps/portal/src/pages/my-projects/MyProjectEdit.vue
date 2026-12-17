<template>
  <div class="edit" :class="`edit--${step}`">
    <main class="edit__main">
      <BaseBackLink class="edit__back" :to="$loc(backRoute)">
        {{ $t(isCreate ? "portal.myProjectEdit.backToList" : "portal.myProjectEdit.back") }}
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

        <fieldset class="edit__panel" :disabled="busy || submitted">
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




        <template>
          <div class="edit__nav">
            <div class="edit__nav-side">
              <BaseButton
                v-if="stepIndex > 0"
                variant="outline"
                size="md"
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
                size="md"
                :disabled="busy"
                @click="goStep(stepIndex + 1)"
              >
                {{ $t("portal.myProjectEdit.next") }}
              </BaseButton>
              <BaseButton
                v-else
                size="md"
                :loading="submitting"
                :disabled="imageUploading || submitted"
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
import { fetchMyProject, submitDeclaration } from "@shared/data/my-projects.js";
import localDeclarationMixin from "../../components/my-projects/declare/local-declaration-mixin.js";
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

const EDITABLE_STATUS = ["rejected"];
const DEFAULT_SCHOOL = "上海交通大学";

function emptyForm() {
  return {
    name: "",
    category: 0,
    categoryName: "",
    school: DEFAULT_SCHOOL,
    cover: "",
    coverFile: null,
    inlineImages: [],
    locations: [],
    summary: "",
    content: "",
    outcomesPlan: [],
    schedule: [],
  };
}

export default {
  name: "MyProjectEdit",
  mixins: [localDeclarationMixin],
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
      submitting: false,
      submitted: false,
      error: "",
      imageUploading: false,
      revision: 0,
      savedRevision: 0,
    };
  },
  computed: {
    dirty() { return this.revision !== this.savedRevision; },
    busy() { return this.submitting || this.imageUploading; },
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
  async beforeRouteLeave(to, from, next) { next(await this.canLeave()); },
  async beforeRouteUpdate(to, from, next) {
    next(to.params.projectId === from.params.projectId && to.name === from.name ? true : await this.canLeave());
  },
  mounted() { window.addEventListener("beforeunload", this.onBeforeUnload); },
  beforeDestroy() { window.removeEventListener("beforeunload", this.onBeforeUnload); },
  created() {
    this.load();
  },
  watch: {
    stepIndex() {
      this.$nextTick(() => {
        this.$el.scrollTop = 0;
      });
    },
    // 创建页和修改页复用组件，切换项目时重置本地保存标识。
    $route(to, from) {
      if (to.name === from.name && to.params.projectId === from.params.projectId) {
        this.applyStepQuery();
        return;
      }
      this.revision = 0;
      this.savedRevision = 0;
      (this.form.inlineImages || []).forEach((image) => URL.revokeObjectURL(image.url));
      this.submitted = false;
      this.restored = false;
      this.localKey = "";
      this.localError = "";
      this.project = null;
      this.form = emptyForm();
      this.stepIndex = 0;
      this.fieldErrors = {};
      this.error = "";
      this.load();
    },
  },
  methods: {
    async canLeave() {
      if (this.busy) return false;
      if (await this.persistLocal()) return true;
      return this.$confirm(this.$t("portal.myProjectEdit.leaveConfirm"));
    },
    onBeforeUnload(event) {
      if (!this.dirty && !this.busy) return;
      event.preventDefault();
      event.returnValue = "";
    },
    async load() {
      this.loading = true;
      this.error = "";
      try {
        if (this.isCreate) { await this.restoreLocal(); return; }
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
            inlineImages: [],
            locations: (p.locations || []).map((l) => ({ ...l })),
            summary: p.summary || "",
            content: p.content || "",
            outcomesPlan: (p.outcomesPlan || []).slice(),
            schedule: (p.schedule || []).map((s) => ({ ...s })),
          };
          await this.restoreLocal();
          this.applyStepQuery();
        }
      } catch (e) {
        this.project = null;
        this.error = this.$notify(e.message || this.$t("portal.myProjectEdit.loadFailed"));
      } finally {
        this.loading = false;
      }
    },
    // 从工作台跳转时可以指定填写步骤。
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
      this.scheduleLocalSave();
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
    goStep(i) {
      if (i < 0 || i >= this.steps.length || i === this.stepIndex || this.busy) return;
      this.stepIndex = i;
      this.revision += 1;
      this.scheduleLocalSave();
    },
    validateBasic() {
      const errors = {};
      if (!String(this.form.name || "").trim()) {
        errors.name = this.$t("portal.myProjectEdit.nameRequired");
      }
      if (Number(this.form.category) === 9 && !String(this.form.categoryName || "").trim()) {
        errors.category = this.$t("portal.myProjectEdit.customCategoryRequired");
      }
      this.fieldErrors = this.$notify(errors);
      return Object.keys(errors).length === 0;
    },
    incompleteStepIndex() {
      return this.stepComplete.findIndex((complete) => !complete);
    },
    async onSubmitForReview() {
      if (this.busy || this.submitted) return;
      const missing = this.incompleteStepIndex();
      if (missing >= 0) {
        this.stepIndex = missing;
        if (missing === 0) this.validateBasic();
        if (missing === 1) this.fieldErrors = this.$notify({ summary: !this.form.summary.trim() ? this.$t("portal.myProjectEdit.requiredField") : "", content: !this.form.content.trim() ? this.$t("portal.myProjectEdit.requiredField") : "" });
        if (missing === 2) this.fieldErrors = this.$notify({ outcomesPlan: this.$t("portal.myProjectEdit.requiredField") });
        if (missing === 3) this.fieldErrors = this.$notify({ schedule: this.$t("portal.myProjectEdit.scheduleIncomplete") });
        this.$nextTick(() => {
          this.$el.scrollTop = 0;
        });
        if (missing === 0 && (!Array.isArray(this.form.locations) || this.form.locations.length === 0)) {
          this.fieldErrors = this.$notify({ location: this.$t("portal.myProjectEdit.locationRequired") });
        } else if (missing === 0 && Number(this.form.category) === 9 && !String(this.form.categoryName || "").trim()) {
          this.fieldErrors = this.$notify({ category: this.$t("portal.myProjectEdit.customCategoryRequired") });
        }
        this.error = this.$notify(this.$t("portal.myProjectEdit.incompleteStep", {
          step: this.steps[missing].label,
        }));
        return;
      }
      this.submitting = true;
      this.error = "";
      try {
        // 编辑页的学校字段允许修改，提交以表单当前值为准；新建页的默认值已由 emptyForm 提供。
        const submitted = await submitDeclaration({ ...this.form, id: this.project?.id });
        this.project = submitted;
        this.submitted = true;
        try { await this.clearLocal(); }
        catch (_) {
          this.savedRevision = this.revision;
          this.error = this.$notify(this.$t("portal.myProjectEdit.localCleanupFailed"));
          return;
        }

        this.submitting = false;
        await this.$router.push(
          this.$loc({
            name: this.$routes.workspace.projects.detail,
            params: { projectId: this.project.id },
          })
        );
      } catch (e) {
        this.error = this.$notify(e.message || this.$t("portal.myProjectEdit.submitFailed"));
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.edit {
  --edit-width: 56rem;
  position: relative;
  min-height: 100%;
}
.edit--content { --edit-width: 68rem; }
.edit--outcomesPlan { --edit-width: 48rem; }
.edit--schedule { --edit-width: 62rem; }
.edit__main {
  position: relative;
  z-index: 1;
  max-width: var(--edit-width);
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 3rem;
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
  margin: 1.1rem 0 1.25rem;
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
.edit__panel {
  position: relative;
  min-width: 0;
  margin: 0;
  padding: 1.5rem 1.75rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 1rem;
  box-shadow: 0 10px 28px color-mix(in srgb, var(--ink) 7%, transparent);
}
/* 申报表单统一字段标题与控件字号。 */
.edit__panel >>> .base-form-item__label,
.edit__panel >>> .schedule-form__locations-label {
  font-size: 16px;
}
.edit__panel >>> input,
.edit__panel >>> textarea,
.edit__panel >>> select,
.edit__panel >>> button,
.edit__panel >>> .base-select__option,
.edit__panel >>> .cover-upload__button,
.edit__nav >>> .base-btn {
  font-size: 14.5px;
}
.edit__panel >>> .basic-form__location-add,
.edit__panel >>> .plan-form__adder {
  font-size: 14px;
}
.edit__err {
  margin-top: 1rem;
  font-size: 0.85rem;
  color: var(--danger);
}
/* 步骤操作按钮统一收紧高度。 */
.edit__nav >>> .base-btn.base-btn--md {
  min-height: 2.35rem;
  padding-block: 0.55rem;
}
.edit__nav {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  margin-top: 1rem;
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
    padding: var(--page-content-top) 1.1rem 2rem;
  }
  .edit__panel {
    padding: 1.1rem 1rem;
  }
  .edit__nav-side >>> .base-btn {
    width: 100%;
  }
}
</style>
