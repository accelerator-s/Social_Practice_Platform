<!-- 输入框 —— v-model 友好。视觉基线来自 ActivityForm input（含 font-size:16px 防 iOS 缩放）。
     invalid 态描边用 --danger。用法：<BaseInput v-model="x" type="email" :invalid="!!err" /> -->
<template>
  <input
    class="base-input"
    :class="{ 'is-invalid': invalid }"
    :id="id || null"
    :type="type"
    :value="value"
    :placeholder="placeholder"
    :disabled="disabled"
    :required="required"
    :aria-invalid="invalid ? 'true' : null"
    @input="$emit('input', $event.target.value)"
    @blur="$emit('blur', $event)"
  />
</template>

<script>
export default {
  name: "BaseInput",
  props: {
    value: { type: [String, Number], default: "" },
    type: { type: String, default: "text" },
    placeholder: { type: String, default: "" },
    id: { type: String, default: "" },
    disabled: { type: Boolean, default: false },
    required: { type: Boolean, default: false },
    invalid: { type: Boolean, default: false },
  },
};
</script>

<style scoped>
.base-input {
  font-family: inherit;
  font-size: 16px; /* ≥16px 防 iOS 聚焦缩放 */
  width: 100%;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--ink);
}
.base-input:focus {
  outline: none;
  border-color: var(--pencil);
}
.base-input::placeholder {
  font-size: 0.8rem;
  color: color-mix(in srgb, var(--ink) 45%, transparent);
  opacity: 1;
}
.base-input.is-invalid {
  border-color: var(--danger);
}
.base-input:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>
