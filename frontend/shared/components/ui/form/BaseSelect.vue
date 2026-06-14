<!-- 下拉 —— 原生 select 套同款描边样式 + chevron 指示。新增组件（现无原生封装）。
     用法：<BaseSelect v-model="x" :options="[{value,label}]" placeholder="请选择" /> -->
<template>
  <div class="base-select" :class="{ 'is-invalid': invalid, 'is-disabled': disabled }">
    <select
      class="base-select__el"
      :id="id || null"
      :value="value"
      :disabled="disabled"
      :required="required"
      :aria-invalid="invalid ? 'true' : null"
      @change="$emit('input', $event.target.value)"
      @blur="$emit('blur', $event)"
    >
      <option v-if="placeholder" value="" disabled>{{ placeholder }}</option>
      <option v-for="opt in normalizedOptions" :key="opt.value" :value="opt.value">
        {{ opt.label }}
      </option>
    </select>
    <BaseIcon name="chevron-down" :size="18" class="base-select__chevron" />
  </div>
</template>

<script>
import BaseIcon from "../BaseIcon.vue";

export default {
  name: "BaseSelect",
  components: { BaseIcon },
  props: {
    value: { type: [String, Number], default: "" },
    // options：字符串数组或 {value,label} 数组。
    options: { type: Array, default: () => [] },
    placeholder: { type: String, default: "" },
    id: { type: String, default: "" },
    disabled: { type: Boolean, default: false },
    required: { type: Boolean, default: false },
    invalid: { type: Boolean, default: false },
  },
  computed: {
    normalizedOptions() {
      return this.options.map((o) =>
        typeof o === "object" ? o : { value: o, label: o }
      );
    },
  },
};
</script>

<style scoped>
.base-select {
  position: relative;
  display: block;
}
.base-select__el {
  font-family: inherit;
  font-size: 16px;
  width: 100%;
  padding: 0.6rem 2.2rem 0.6rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--ink);
  appearance: none;
  -webkit-appearance: none;
  cursor: pointer;
}
.base-select__el:focus {
  outline: none;
  border-color: var(--pencil);
}
.base-select.is-invalid .base-select__el {
  border-color: var(--danger);
}
.base-select.is-disabled {
  opacity: 0.6;
}
.base-select__chevron {
  position: absolute;
  right: 0.7rem;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
  opacity: 0.7;
  color: var(--ink);
}
</style>
