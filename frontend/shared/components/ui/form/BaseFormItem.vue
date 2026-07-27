<!-- 字段容器 —— label（必填星 *）+ 控件 slot + 字段级错误（--danger）。
     桌面（≥48rem）走「标签左、控件右」水平网格，对齐后台表单惯例；
     窄屏或传 stacked 时保持纵排（窄卡场景：注册/改密/对话框表单）。
     可独立使用（传 :error），或嵌在 BaseForm 内由其按 name 自动回填错误。 -->
<template>
  <div class="base-form-item" :class="{ 'is-invalid': displayError, 'is-stacked': stacked }">
    <label v-if="label" class="base-form-item__label" :for="forId || null">
      {{ label }}<span v-if="required" class="base-form-item__req">*</span>
    </label>
    <div class="base-form-item__control">
      <slot />
      <p v-if="displayError" class="base-form-item__error">{{ displayError }}</p>
    </div>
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
    // 强制纵排：窄卡（登录侧栏、对话框）里水平布局放不下。
    stacked: { type: Boolean, default: false },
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
  font-size: 0.9rem;
  color: var(--ink);
}
.base-form-item__req {
  color: var(--danger);
  margin-left: 0.2rem;
}
.base-form-item__control {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  min-width: 0;
}
.base-form-item__error {
  font-size: 0.8rem;
  color: var(--danger);
  margin: 0;
}
@media (min-width: 48rem) {
  .base-form-item:not(.is-stacked) {
    display: grid;
    grid-template-columns: 10rem 1fr;
    column-gap: 1.5rem;
    align-items: start;
  }
  .base-form-item:not(.is-stacked) .base-form-item__label {
    padding-top: 0.65rem;
  }
  .base-form-item:not(.is-stacked) .base-form-item__control {
    grid-column: 2;
  }
}
</style>
