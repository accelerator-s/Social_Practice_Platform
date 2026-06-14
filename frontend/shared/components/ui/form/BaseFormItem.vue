<!-- 字段容器 —— label（必填星 *）+ 控件 slot + 字段级错误（--danger）。
     来源：ActivityForm 的 label+控件 三明治，升级为字段级错误提示。
     可独立使用（传 :error），或嵌在 BaseForm 内由其按 name 自动回填错误。 -->
<template>
  <div class="base-form-item" :class="{ 'is-invalid': displayError }">
    <label v-if="label" class="base-form-item__label" :for="forId || null">
      {{ label }}<span v-if="required" class="base-form-item__req">*</span>
    </label>
    <slot />
    <p v-if="displayError" class="base-form-item__error">{{ displayError }}</p>
  </div>
</template>

<script>
export default {
  name: "BaseFormItem",
  inject: {
    baseForm: { default: null },
  },
  props: {
    label: { type: String, default: "" },
    required: { type: Boolean, default: false },
    // 字段名：嵌在 BaseForm 内时用于从 form.errors 取错误。
    name: { type: String, default: "" },
    // 独立使用时直接传错误文字。
    error: { type: String, default: "" },
    // label 的 for（绑控件 id）。
    forId: { type: String, default: "" },
  },
  computed: {
    displayError() {
      if (this.error) return this.error;
      if (this.baseForm && this.name) return this.baseForm.errors[this.name] || "";
      return "";
    },
  },
};
</script>

<style scoped>
.base-form-item {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}
.base-form-item__label {
  font-size: 0.85rem;
  letter-spacing: 0.05em;
}
.base-form-item__req {
  color: var(--pencil);
  margin-left: 0.2rem;
}
.base-form-item__error {
  font-size: 0.8rem;
  color: var(--danger);
}
</style>
