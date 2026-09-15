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

    <p class="status ok" v-if="status === 'ok'">{{ $t("portal.activityForm.ok") }}</p>
    <p class="status err" v-if="status === 'err'">{{ errMessage || $t("portal.activityForm.err") }}</p>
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
      this.errors = errors;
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
        this.form = this.initForm();
        this.errors = {};

      } catch (e) {
        if (this.activity.id !== activityId) return;
        // 后端的报错（已报名、名额已满等）是可读中文，直接透出。
        this.status = "err";
        this.errMessage = (e && e.message) || "";
      } finally {
        this.submitting = false;
      }
    },
  },
};
</script>

<style scoped>
.activity-form {
  display: flex;
  flex-direction: column;
  gap: 1.15rem;
  width: 100%;
  margin-top: 2.25rem;
  padding-bottom: 0.75rem;
}
.activity-form >>> .base-form-item {
  display: grid;
  grid-template-columns: 7.5rem minmax(0, 1fr);
  column-gap: 1.3rem;
  row-gap: 0.45rem;
  align-items: center;
}
.activity-form >>> .base-form-item__label {
  display: inline-flex;
  align-items: center;
  align-self: center;
  font-size: 0.9rem;
  letter-spacing: 0.04em;
  line-height: 1.4;
  white-space: nowrap;
}
.activity-form >>> .base-input,
.activity-form >>> .base-textarea {
  min-width: 0;
  padding: 0.78rem 1rem;
}
.activity-form >>> .base-form-item.is-textarea {
  align-items: start;
}
.activity-form >>> .base-form-item.is-textarea .base-form-item__label {
  padding-top: 0.78rem;
}
.activity-form >>> .base-textarea {
  min-height: 9.4rem;
}
.activity-form >>> .base-btn {
  width: 100%;
  margin-top: 0.35rem;
  margin-bottom: 0.45rem;
  padding-top: 0.82rem;
  padding-bottom: 0.82rem;
  font-size: 1rem;
}
.status {
  font-size: 0.9rem;
  line-height: 1.6;
}
.status.ok {
  color: var(--ok);
}
.status.err {
  color: var(--danger);
}
@media (max-width: 48rem) {
  .activity-form >>> .base-form-item {
    grid-template-columns: 1fr;
  }
  .activity-form >>> .base-form-item.is-textarea .base-form-item__label {
    padding-top: 0;
  }
}
</style>
