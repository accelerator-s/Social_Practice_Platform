<!-- Discourse 风格 Markdown 编辑器：工具栏 + 编辑区，工具栏右端图标切换到渲染预览。
     文本变换在 shared/markdown/editing.js，上传由调用方以 uploadImage 注入。 -->
<template>
  <div class="md-editor">
    <MarkdownToolbar
      :uploading="uploading"
      :can-upload="!!uploadImage"
      :previewing="previewing"
      @command="runCommand"
      @upload-image="onUploadImage"
      @toggle-preview="togglePreview"
    />
    <textarea
      v-show="!previewing"
      ref="input"
      class="md-editor__input"
      :value="value"
      :aria-label="label || placeholder"
      :readonly="uploading"
      :rows="rows"
      :placeholder="placeholder"
      @input="$emit('input', $event.target.value)"
    ></textarea>
    <div v-show="previewing" class="md-editor__preview" :style="{ minHeight: rows * 1.6 + 'em' }">
      <MarkdownView v-if="value && value.trim()" :source="value" />
      <p v-else class="md-editor__preview-empty">{{ $t("common.markdown.previewEmpty") }}</p>
    </div>
    <p v-if="uploading" class="md-editor__status">{{ $t("common.markdown.uploading") }}</p>
  </div>
</template>

<script>
import MarkdownToolbar from "./MarkdownToolbar.vue";
import MarkdownView from "./MarkdownView.vue";
import { wrapSelection, prefixLines, insertBlock, codeBlock } from "../../markdown/editing.js";

export default {
  name: "MarkdownEditor",
  components: { MarkdownToolbar, MarkdownView },
  props: {
    value: { type: String, default: "" },
    rows: { type: Number, default: 14 },
    placeholder: { type: String, default: "" },
    label: { type: String, default: "" },
    // 未保存的项目不提供上传接口。
    uploadImage: { type: Function, default: null },
  },
  data() {
    return { uploading: false, previewing: false };
  },
  methods: {
    togglePreview() {
      if (this.uploading) return;
      this.previewing = !this.previewing;
      if (!this.previewing) {
        this.$nextTick(() => this.$refs.input.focus());
      }
    },
    runCommand(command) {
      if (this.uploading || this.previewing) return;
      const input = this.$refs.input;
      const text = this.value;
      const start = input.selectionStart;
      const end = input.selectionEnd;

      let result = null;
      switch (command) {
        case "bold":
          result = wrapSelection(text, start, end, "**", "**", this.$t("common.markdown.bold"));
          break;
        case "italic":
          result = wrapSelection(text, start, end, "*", "*", this.$t("common.markdown.italic"));
          break;
        case "inlineCode":
          result = wrapSelection(text, start, end, "`", "`", "code");
          break;
        case "link": {
          const selected = text.slice(start, end);
          const label = selected || this.$t("common.markdown.linkText");
          const block = "[" + label + "](https://)";
          result = {
            text: text.slice(0, start) + block + text.slice(end),
            // 选中 URL 部分便于直接替换。
            selStart: start + label.length + 3,
            selEnd: start + block.length - 1,
          };
          break;
        }
        case "heading":
          result = prefixLines(text, start, end, "## ", /^#{1,6}\s+/);
          break;
        case "quote":
          result = prefixLines(text, start, end, "> ", /^>\s+/);
          break;
        case "bulletList":
          result = prefixLines(text, start, end, "- ", /^-\s+/);
          break;
        case "orderedList":
          result = prefixLines(text, start, end, (i) => i + 1 + ". ", /^\d+\.\s+/);
          break;
        case "codeBlock":
          result = codeBlock(text, start, end);
          break;
        default:
          return;
      }
      this.applyResult(result);
    },
    applyResult(result) {
      this.$emit("input", result.text);
      this.$nextTick(() => {
        const input = this.$refs.input;
        input.focus();
        input.setSelectionRange(result.selStart, result.selEnd);
      });
    },
    async onUploadImage(file) {
      if (!this.uploadImage || this.uploading) return;
      const input = this.$refs.input;
      const start = input.selectionStart;
      const end = input.selectionEnd;
      this.uploading = true;
      this.$emit("uploading", true);
      try {
        const url = await this.uploadImage(file);
        const alt = this.$t("common.markdown.imageAlt");
        const block = "![" + alt + "](" + url + ")";
        // 选中 alt，上传完成后可直接输入描述。
        this.applyResult(insertBlock(this.value, start, end, block, [2, 2 + alt.length]));
      } catch (error) {
        this.$emit("upload-error", error);
      } finally {
        this.uploading = false;
        this.$emit("uploading", false);
      }
    },
  },
};
</script>

<style scoped>
.md-editor { min-width: 0; }
.md-editor__input {
  display: block;
  font-family: inherit;
  font-size: 1rem;
  line-height: 1.7;
  width: 100%;
  padding: 0.7rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: 0 0 var(--radius-sm) var(--radius-sm);
  background: var(--surface);
  color: var(--ink);
  resize: vertical;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}
.md-editor__input:focus {
  outline: none;
  border-color: var(--pencil);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent);
}
.md-editor__preview {
  padding: 0.7rem 0.9rem;
  border: 1px solid var(--border);
  border-radius: 0 0 var(--radius-sm) var(--radius-sm);
  background: var(--surface);
  overflow-y: auto;
}
.md-editor__preview-empty {
  margin: 0;
  font-size: 0.85rem;
  opacity: 0.5;
}
.md-editor__status {
  margin: 0.4rem 0 0;
  font-size: 0.8rem;
  opacity: 0.7;
}
</style>
