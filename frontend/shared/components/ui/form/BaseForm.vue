<!-- 表单编排：轻量纯前端校验封装（无依赖、不发请求）。
     用法：
       <BaseForm :model="form" :rules="rules" @submit="onValid" @invalid="onErrors">
         <BaseFormItem label="邮箱" name="email" required>
           <BaseInput v-model="form.email" :invalid="!!$refs.form.errors.email" />
         </BaseFormItem>
         <BaseButton type="submit">提交</BaseButton>
       </BaseForm>
     提交时跑 rules：失败弹出错误提示、$emit('invalid', errors)，并经 provide 保留字段无效状态；
     通过则清空错误并 $emit('submit', model)。errors 也作为暴露状态供模板/控件 invalid 态读取。 -->
<template>
  <form class="base-form" novalidate @submit.prevent="onSubmit">
    <slot :errors="errors" />
  </form>
</template>

<script>
import { validateModel } from "./validators.js";

export default {
  name: "BaseForm",
  provide() {
    // 把自身暴露给后代 BaseFormItem 以便按 name 取错误。
    return { baseForm: this };
  },
  props: {
    // 数据对象（v-model 绑定的字段集合）。
    model: { type: Object, required: true },
    // 规则表：{ fieldName: [rule, ...] }。
    rules: { type: Object, default: () => ({}) },
  },
  data() {
    return { errors: {} };
  },
  methods: {
    // 跑全量校验，返回是否通过；同时更新 errors。
    validate() {
      this.errors = this.$notify(validateModel(this.rules, this.model));
      return Object.keys(this.errors).length === 0;
    },
    clearErrors() {
      this.errors = {};
    },
    onSubmit() {
      if (this.validate()) {
        this.$emit("submit", this.model);
      } else {
        this.$emit("invalid", { ...this.errors });
      }
    },
  },
};
</script>

<style scoped>
.base-form {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}
</style>
