<template>
  <form class="activity-form" @submit.prevent="onSubmit">
    <div class="field" v-for="f in activity.registerFields" :key="f.key">
      <label :for="f.key">
        {{ f.label }}<span class="req" v-if="f.required">*</span>
      </label>
      <textarea
        v-if="f.type === 'textarea'"
        :id="f.key"
        v-model="form[f.key]"
        :required="f.required"
        rows="3"
      ></textarea>
      <input
        v-else
        :id="f.key"
        :type="inputType(f.type)"
        v-model="form[f.key]"
        :required="f.required"
      />
    </div>

    <button class="submit" type="submit" :disabled="submitting">
      {{ submitting ? "提交中…" : "提交报名" }}
    </button>

    <p class="status ok" v-if="status === 'ok'">报名成功！我们会尽快与你联系。</p>
    <p class="status err" v-if="status === 'err'">提交失败，请稍后重试。</p>
  </form>
</template>

<script>
// 按 activity.registerFields 动态渲染表单，提交走数据层 submitRegistration。
import { submitRegistration } from "../../data/api.js";

export default {
  name: "ActivityForm",
  props: { activity: { type: Object, required: true } },
  data() {
    return { form: this.initForm(), submitting: false, status: null };
  },
  watch: {
    "activity.id"() {
      this.form = this.initForm();
      this.status = null;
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
    async onSubmit() {
      this.submitting = true;
      this.status = null;
      try {
        await submitRegistration(this.activity.id, { ...this.form });
        this.status = "ok";
        this.form = this.initForm();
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
.field {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}
label {
  font-size: 0.85rem;
  letter-spacing: 0.05em;
}
.req {
  color: var(--pencil);
  margin-left: 0.2rem;
}
input,
textarea {
  font-family: inherit;
  font-size: 16px; /* ≥16px 防 iOS 聚焦缩放 */
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--ink);
}
input:focus,
textarea:focus {
  outline: none;
  border-color: var(--pencil);
}
.submit {
  margin-top: 0.4rem;
  padding: 0.7rem 1.4rem;
  background: var(--pencil);
  color: var(--on-accent);
  border: none;
  border-radius: 3px;
  font-size: 0.95rem;
  letter-spacing: 0.1em;
}
.submit:disabled {
  opacity: 0.6;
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
