<template>
  <form class="activity-form" novalidate @submit.prevent="onSubmit">
    <BaseFormItem
      v-for="f in activity.registerFields"
      :key="f.key"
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

    <BaseButton type="submit" :loading="submitting">提交报名</BaseButton>

    <p class="status ok" v-if="status === 'ok'">报名成功！我们会尽快与你联系。</p>
    <p class="status err" v-if="status === 'err'">提交失败，请稍后重试。</p>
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
    return { form: this.initForm(), submitting: false, status: null, errors: {} };
  },
  watch: {
    "activity.id"() {
      this.form = this.initForm();
      this.status = null;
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
      if (!this.validate()) return;
      this.submitting = true;
      this.status = null;
      try {
        await submitRegistration(this.activity.id, { ...this.form });
        this.status = "ok";
        this.form = this.initForm();
        this.errors = {};
      } catch (e) {
        this.status = "err";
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
  gap: 1.1rem;
  max-width: 28rem;
}
.status {
  font-size: 0.9rem;
}
.status.ok {
  color: var(--ok);
}
.status.err {
  color: var(--pencil);
}
</style>
