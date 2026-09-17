<!-- 正文插图先保存在浏览器，随申报材料一并提交。 -->
<template>
  <div class="content-form">
    <BaseFormItem
      :label="$t('portal.myProjectEdit.summary')"
      required
      :error="errors.summary"
      for-id="declare-summary"
    >
      <BaseTextarea
        id="declare-summary"
        :value="value.summary"
        :rows="4"
        :invalid="!!errors.summary"
        @input="patch({ summary: $event })"
      />
    </BaseFormItem>

    <BaseFormItem :label="$t('portal.myProjectEdit.contentBlocks')" required :error="errors.content">
      <MarkdownEditor
        :value="value.content || ''"
        :rows="16"
        :placeholder="$t('common.markdown.hint')"
        :upload-image="doUploadImage"
        :label="$t('portal.myProjectEdit.contentBlocks')"
        @uploading="$emit('uploading', $event)"
        @input="onContentInput"
        @upload-error="onUploadError"
      />
      <p v-if="uploadError" class="content-form__upload-error">{{ uploadError }}</p>
    </BaseFormItem>
  </div>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import MarkdownEditor from "@shared/components/markdown/MarkdownEditor.vue";

export default {
  name: "ContentForm",
  components: { BaseFormItem, BaseTextarea, MarkdownEditor },
  props: {
    // value: { summary, content }，content 为 Markdown 原文。
    value: { type: Object, required: true },
    errors: { type: Object, default: () => ({}) },
  },
  data() {
    return { uploadError: "" };
  },
  methods: {
    patch(partial) {
      this.$emit("input", { ...this.value, ...partial });
    },
    onContentInput(content) {
      this.uploadError = "";
      this.patch({ content });
    },
    async doUploadImage(file) {
      this.uploadError = "";
      if (!["image/png", "image/jpeg"].includes(file.type)) {
        throw new Error(this.$t("portal.myProjectEdit.coverInvalidType"));
      }
      if (file.size > 5 * 1024 * 1024) throw new Error(this.$t("portal.myProjectEdit.imageTooLarge"));
      const url = URL.createObjectURL(file);
      this.patch({ inlineImages: [...(this.value.inlineImages || []), { url, file }] });
      await this.$nextTick();
      return url;
    },
    onUploadError(error) {
      this.uploadError =
        (error && error.message) || this.$t("common.markdown.uploadFailed");
    },
  },
};
</script>

<style scoped>
.content-form {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}
.content-form__hint { margin-top: 0.5rem; color: var(--ink-secondary); font-size: 0.875rem; line-height: 1.6; }
.content-form__upload-error {
  margin: 0.5rem 0 0;
  font-size: 0.82rem;
  color: var(--danger);
}
</style>
