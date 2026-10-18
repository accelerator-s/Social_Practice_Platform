<!-- 分类名称与说明两栏，新建和编辑共用。 -->
<template>
  <div class="cat-fields">
    <BaseFormItem stacked :label="$t('outcome.categoryName')" required for-id="out-category-name">
      <BaseInput id="out-category-name" ref="name" :value="value.name" maxlength="80" :invalid="nameMissing" :disabled="disabled" @input="patch({ name: $event })" />
      <p v-if="nameMissing" class="cat-fields__error" role="alert">{{ $t('outcome.categoryRequired') }}</p>
    </BaseFormItem>
    <BaseFormItem stacked :label="$t('outcome.categoryDescription')" for-id="out-category-description">
      <BaseInput
        id="out-category-description"
        :value="value.description"
        maxlength="2000"
        :placeholder="$t('outcome.categoryDescriptionHint')"
        :disabled="disabled"
        @input="patch({ description: $event })"
      />
    </BaseFormItem>
  </div>
</template>

<script>
import BaseFormItem from '@shared/components/ui/form/BaseFormItem.vue';
import BaseInput from '@shared/components/ui/form/BaseInput.vue';

export default {
  name: 'OutcomeCategoryFields',
  components: { BaseFormItem, BaseInput },
  props: {
    value: { type: Object, required: true },
    disabled: { type: Boolean, default: false },
    autofocus: { type: Boolean, default: false },
    nameMissing: { type: Boolean, default: false },
  },
  mounted() {
    if (this.autofocus) this.$nextTick(() => { const el = this.$refs.name && (this.$refs.name.$el || this.$refs.name); if (el && el.focus) el.focus(); });
  },
  methods: {
    patch(partial) { this.$emit('input', { ...this.value, ...partial }); },
  },
};
</script>

<style scoped>
.cat-fields { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 2fr); gap: .8rem; }
.cat-fields__error { margin-top: .35rem; font-size: .78rem; color: var(--danger); }
@media (max-width: 40rem) { .cat-fields { grid-template-columns: 1fr; } }
</style>
