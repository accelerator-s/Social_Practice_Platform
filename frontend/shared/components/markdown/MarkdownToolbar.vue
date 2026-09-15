<!-- Markdown 编辑器工具栏：只发命令，不碰文本；插图走隐藏 file input。
     右端图标在编辑/预览两种视图间切换，预览时格式按钮整组禁用。 -->
<template>
  <div class="md-toolbar" role="toolbar">
    <button
      v-for="item in items"
      :key="item.command"
      type="button"
      class="md-toolbar__btn"
      :title="$t(item.labelKey)"
      :aria-label="$t(item.labelKey)"
      :disabled="uploading || previewing"
      @click="$emit('command', item.command)"
    >
      <BaseIcon :name="item.icon" :size="17" />
    </button>
    <button
      v-if="canUpload"
      type="button"
      class="md-toolbar__btn"
      :title="$t('common.markdown.image')"
      :aria-label="$t('common.markdown.image')"
      :disabled="uploading || previewing"
      @click="$refs.file.click()"
    >
      <BaseIcon name="image" :size="17" />
    </button>
    <input
      ref="file"
      type="file"
      accept="image/png,image/jpeg"
      class="md-toolbar__file"
      @change="onFilePicked"
    />
    <button
      type="button"
      :disabled="uploading"
      class="md-toolbar__btn md-toolbar__btn--toggle"
      :class="{ 'is-on': previewing }"
      :title="$t(previewing ? 'common.markdown.edit' : 'common.markdown.preview')"
      :aria-label="$t(previewing ? 'common.markdown.edit' : 'common.markdown.preview')"
      @click="$emit('toggle-preview')"
    >
      <BaseIcon :name="previewing ? 'edit' : 'eye'" :size="17" />
    </button>
  </div>
</template>

<script>
import BaseIcon from "../ui/BaseIcon.vue";

const ITEMS = [
  { command: "bold", labelKey: "common.markdown.bold", icon: "bold" },
  { command: "italic", labelKey: "common.markdown.italic", icon: "italic" },
  { command: "heading", labelKey: "common.markdown.heading", icon: "heading" },
  { command: "quote", labelKey: "common.markdown.quote", icon: "quote" },
  { command: "inlineCode", labelKey: "common.markdown.inlineCode", icon: "inline-code" },
  { command: "codeBlock", labelKey: "common.markdown.codeBlock", icon: "code-block" },
  { command: "bulletList", labelKey: "common.markdown.bulletList", icon: "list-ul" },
  { command: "orderedList", labelKey: "common.markdown.orderedList", icon: "list-ol" },
  { command: "link", labelKey: "common.markdown.link", icon: "link" },
];

export default {
  name: "MarkdownToolbar",
  components: { BaseIcon },
  props: {
    canUpload: { type: Boolean, default: false },
    uploading: { type: Boolean, default: false },
    previewing: { type: Boolean, default: false },
  },
  data() {
    return { items: ITEMS };
  },
  methods: {
    onFilePicked(event) {
      const file = event.target.files && event.target.files[0];
      // 重置 value，连续选同一文件也会再次触发 change。
      event.target.value = "";
      if (file) this.$emit("upload-image", file);
    },
  },
};
</script>

<style scoped>
.md-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.15rem;
  padding: 0.3rem 0.4rem;
  border: 1px solid var(--border);
  border-bottom: none;
  border-radius: var(--radius-sm) var(--radius-sm) 0 0;
  background: var(--surface);
}
.md-toolbar__btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2.5rem;
  height: 2.5rem;
  padding: 0;
  border: none;
  border-radius: 4px;
  background: none;
  color: var(--ink);
  opacity: 0.7;
  cursor: pointer;
  transition: color 0.18s ease, opacity 0.18s ease, background 0.18s ease;
}
.md-toolbar__btn:hover:not(:disabled) {
  opacity: 1;
  color: var(--pencil);
  background: var(--accent-soft);
}
.md-toolbar__btn:disabled {
  opacity: 0.3;
  cursor: default;
}
.md-toolbar__btn--toggle {
  margin-left: auto;
}
.md-toolbar__btn--toggle.is-on {
  opacity: 1;
  color: var(--pencil);
  background: var(--accent-soft);
}
.md-toolbar__file {
  display: none;
}
</style>
