<!-- 多行输入 —— 同 BaseInput 样式 + rows。视觉基线来自 ActivityForm textarea。 -->
<template>
  <textarea
    class="base-textarea"
    :class="{ 'is-invalid': invalid }"
    :id="id || null"
    :value="value"
    :placeholder="placeholder"
    :disabled="disabled"
    :required="required"
    :rows="rows"
    :aria-invalid="invalid ? 'true' : null"
    @input="$emit('input', $event.target.value)"
    @blur="$emit('blur', $event)"
  ></textarea>
</template>

<script>
export default {
  name: "BaseTextarea",
  props: {
    value: { type: String, default: "" },
    placeholder: { type: String, default: "" },
    id: { type: String, default: "" },
    rows: { type: [Number, String], default: 3 },
    disabled: { type: Boolean, default: false },
    required: { type: Boolean, default: false },
    invalid: { type: Boolean, default: false },
  },
};
</script>

<style scoped>
.base-textarea {
  font-family: inherit;
  font-size: 16px;
  width: 100%;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--ink);
  resize: vertical;
}
.base-textarea:focus {
  outline: none;
  border-color: var(--pencil);
}
.base-textarea::placeholder {
  font-size: 0.8rem;
  color: color-mix(in srgb, var(--ink) 45%, transparent);
  opacity: 1;
}
.base-textarea.is-invalid {
  border-color: var(--danger);
}
.base-textarea:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>
