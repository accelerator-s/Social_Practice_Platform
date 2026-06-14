<!-- 四步项目编辑（模拟）—— 简介 / 成员 / 预期成果 / 行程。保存仅校验并模拟成功，不落库。
     仅负责人可进入（viewerRole==='owner' 为模拟权限）；非负责人显示只读提示。 -->
<template>
  <div class="edit">
    <PaperBackdrop />
    <WorkspaceHeader />
    <main class="edit__main">
      <router-link
        class="edit__back"
        :to="{ name: 'ProjectManage', params: { id: $route.params.id } }"
      >
        返回项目
      </router-link>

      <BaseLoading v-if="loading" text="加载中…" />

      <BaseEmpty v-else-if="!project" text="未找到该项目" icon="alert" />

      <BaseEmpty
        v-else-if="!canEdit"
        text="只有项目负责人可以编辑（模拟权限）"
        icon="alert"
      />

      <template v-else>
        <HeadingSeparator caption="EDIT · 项目编辑" />
        <h1 class="edit__title">编辑「{{ project.name }}」</h1>

        <ol class="edit__steps">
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
            <BaseFormItem label="项目名称" name="name" required for-id="edit-name">
              <BaseInput id="edit-name" v-model="form.name" :invalid="invalid('name')" />
            </BaseFormItem>
            <BaseFormItem label="项目简介" name="summary" required for-id="edit-summary">
              <BaseTextarea id="edit-summary" v-model="form.summary" :rows="4" :invalid="invalid('summary')" />
            </BaseFormItem>
            <p v-if="saved" class="edit__ok">已保存（模拟，未真正落库）。</p>
            <p v-if="error" class="edit__err">{{ error }}</p>
            <BaseButton type="submit" :loading="saving">保存简介</BaseButton>
          </BaseForm>

          <!-- 步骤 2：成员（只读展示，编辑入口在项目管理页） -->
          <MembersPanel v-show="step === 'members'" :members="project.members" :can-manage="false" />

          <!-- 步骤 3：预期成果 -->
          <OutcomesPanel v-show="step === 'outcomes'" :outcomes="project.outcomes" :can-manage="false" />

          <!-- 步骤 4：行程 -->
          <SchedulePanel v-show="step === 'schedule'" :schedule="project.schedule" />
        </section>

        <div class="edit__nav">
          <BaseButton variant="outline" size="sm" :disabled="stepIndex === 0" @click="prev">
            上一步
          </BaseButton>
          <BaseButton variant="outline" size="sm" :disabled="stepIndex === steps.length - 1" @click="next">
            下一步
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchWorkspaceProject, saveWorkspaceProject } from "@shared/data/workspace.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseForm from "@shared/components/ui/form/BaseForm.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import { required } from "@shared/components/ui/form/validators.js";
import WorkspaceHeader from "../../components/shell/WorkspaceHeader.vue";
import MembersPanel from "../../components/manage/MembersPanel.vue";
import OutcomesPanel from "../../components/manage/OutcomesPanel.vue";
import SchedulePanel from "../../components/manage/SchedulePanel.vue";

const STEPS = [
  { label: "简介", value: "intro" },
  { label: "成员", value: "members" },
  { label: "预期成果", value: "outcomes" },
  { label: "行程", value: "schedule" },
];

export default {
  name: "ProjectEdit",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseForm,
    BaseFormItem,
    BaseInput,
    BaseTextarea,
    BaseButton,
    BaseEmpty,
    BaseLoading,
    WorkspaceHeader,
    MembersPanel,
    OutcomesPanel,
    SchedulePanel,
  },
  data() {
    return {
      project: null,
      loading: true,
      stepIndex: 0,
      steps: STEPS,
      form: { name: "", summary: "" },
      rules: { name: [required()], summary: [required()] },
      saving: false,
      saved: false,
      error: "",
    };
  },
  computed: {
    step() {
      return this.steps[this.stepIndex].value;
    },
    canEdit() {
      return !!this.project && this.project.viewerRole === "owner";
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.project = await fetchWorkspaceProject(this.$route.params.id);
      if (this.project) {
        this.form.name = this.project.name;
        this.form.summary = this.project.summary;
      }
      this.loading = false;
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
        await saveWorkspaceProject({ id: this.project.id, ...this.form });
        this.saved = true;
      } catch (e) {
        this.error = e.message || "保存失败，请重试";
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
  padding: 2rem 2rem 4rem;
}
.edit__back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 1.4rem;
}
.edit__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.edit__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
  margin-top: 0.4rem;
}
.edit__steps {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem 1.4rem;
  list-style: none;
  margin-top: 1.8rem;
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
