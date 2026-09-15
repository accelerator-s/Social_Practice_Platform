<!-- 申报第二步：项目简介 + Markdown 正文（工具栏图标切换编辑/预览，插图上传到项目资源下）。 -->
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
        :upload-image="projectId ? doUploadImage : null"
        :label="$t('portal.myProjectEdit.contentBlocks')"
        @uploading="$emit('uploading', $event)"
        @input="onContentInput"
        @upload-error="onUploadError"
      />
      <p v-if="!projectId" class="content-form__hint">{{ $t("portal.myProjectEdit.saveBeforeImage") }}</p>
      <p v-if="uploadError" class="content-form__upload-error">{{ uploadError }}</p>
    </BaseFormItem>
  </div>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import MarkdownEditor from "@shared/components/markdown/MarkdownEditor.vue";
import { uploadContentImage } from "@shared/data/my-projects.js";

export default {
  name: "ContentForm",
  components: { BaseFormItem, BaseTextarea, MarkdownEditor },
  props: {
    // value: { summary, content }，content 为 Markdown 原文。
    value: { type: Object, required: true },
    errors: { type: Object, default: () => ({}) },
    // 正文可以先写，上传插图需要已保存的项目。
    projectId: { type: [String, Number], default: null },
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
      const resp = await uploadContentImage(this.projectId, file);
      return resp.url;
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
