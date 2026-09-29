<template>
  <form class="activity-form" novalidate @submit.prevent="onSubmit">
    <BaseFormItem
      v-for="f in activity.registerFields"
      :key="f.key"
      stacked
      class="activity-form__field"
      :class="{ 'is-textarea': f.type === 'textarea' }"
      :label="f.label"
      :required="f.required"
      :for-id="f.key"
      :error="errors[f.key]"
    >
      <BaseTextarea
        v-if="f.type === 'textarea'"
        :id="f.key"
        v-model="form[f.key]"
        :rows="3"
        :invalid="!!errors[f.key]"
      />
      <BaseInput
        v-else
        :id="f.key"
        :type="inputType(f.type)"
        v-model="form[f.key]"
        :invalid="!!errors[f.key]"
      />
    </BaseFormItem>

    <BaseButton type="submit" :loading="submitting">{{ $t("portal.activityForm.submit") }}</BaseButton>


  </form>
</template>

<script>
// 按 activity.registerFields 动态渲染表单，提交走数据层 submitRegistration。
// 校验为纯前端：必填字段空值时标错并阻止提交，不发请求。
import { submitRegistration } from "@shared/data/api.js";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import { required, email, runRules } from "@shared/components/ui/form/validators.js";

export default {
  name: "ActivityForm",
  components: { BaseFormItem, BaseInput, BaseTextarea, BaseButton },
  props: { activity: { type: Object, required: true } },
  data() {
    return { form: this.initForm(), submitting: false, status: null, errMessage: "", errors: {} };
  },
  watch: {
    "activity.id"() {
      this.form = this.initForm();
      this.status = null;
      this.errMessage = "";
      this.errors = {};
    },
  },
  methods: {
    initForm() {
      const f = {};
      for (const field of this.activity.registerFields || []) f[field.key] = "";
      return f;
    },
    inputType(type) {
      return ["text", "tel", "email", "number"].includes(type) ? type : "text";
    },
    fieldRules(f) {
      const rules = [];
      if (f.required) rules.push(required());
      if (f.type === "email") rules.push(email());
      return rules;
    },
    validate() {
      const errors = {};
      for (const f of this.activity.registerFields || []) {
        const err = runRules(this.fieldRules(f), this.form[f.key]);
        if (err) errors[f.key] = err;
      }
      this.errors = this.$notify(errors);
      return Object.keys(errors).length === 0;
    },
    async onSubmit() {
      if (this.submitting) return;
      const activityId = this.activity.id;
      if (!this.validate()) return;
      this.submitting = true;
      this.status = null;
      this.errMessage = "";
      try {
        await submitRegistration(activityId, { ...this.form });
        this.$emit("registered", activityId);
        if (this.activity.id !== activityId) return;
        this.status = "ok";
        this.$notify(this.$t("portal.activityForm.ok"));
        this.form = this.initForm();
        this.errors = {};

      } catch (e) {
        if (this.activity.id !== activityId) return;
        // 后端的报错（已报名、名额已满等）是可读中文，直接透出。
        this.status = "err";
        this.errMessage = this.$notify((e && e.message) || this.$t("portal.activityForm.err"));
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.activity-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1.1rem;
  width: 100%;
  margin-top: 1.5rem;
  padding-top: 1.5rem;
  border-top: 1px solid var(--border);
}
.activity-form__field { min-width: 0; }
.activity-form__field.is-textarea, .activity-form > .base-btn, .status { grid-column: 1 / -1; }
.activity-form > .base-btn { justify-self: start; min-width: 8rem; }
.status { font-size: 0.85rem; line-height: 1.6; }
.status.ok { color: var(--ok); }
.status.err { color: var(--danger); }
@media (max-width: 36rem) {
  .activity-form { grid-template-columns: 1fr; }
  .activity-form > .base-btn { width: 100%; }
}
</style>
