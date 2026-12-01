<!-- 成果文件区：点击或拖入文件，图片直接给缩略图。格式和大小在这里先拦一遍，
     后端仍会按魔数重新校验。 -->
<template>
  <div class="file-drop">
    <label
      class="file-drop__zone"
      :class="{ 'is-over': dragging, 'has-files': files.length }"
      :for="inputId"
      @dragenter.prevent="dragging = true"
      @dragover.prevent="dragging = true"
      @dragleave.prevent="dragging = false"
      @drop.prevent="onDrop"
    >
      <BaseIcon name="upload" :size="26" />
      <span class="file-drop__title">{{ $t(multiple ? 'outcome.dropFiles' : 'outcome.dropFile') }}</span>
      <span class="file-drop__hint">{{ $t(`outcome.${type}Hint`) }}</span>
      <span v-if="multiple" class="file-drop__hint">{{ $t('outcome.filesHint') }}</span>
      <span v-if="existingFile && !files.length" class="file-drop__existing">{{ $t('outcome.keepFile', { name: existingFile }) }}</span>
    </label>
    <input
      :id="inputId"
      ref="input"
      class="file-drop__input"
      type="file"
      :accept="accept"
      :multiple="multiple"
      @change="onChange"
    />
    <ul v-if="files.length" class="file-drop__list">
      <li v-for="(file, index) in files" :key="index + file.name" class="file-drop__item">
        <img v-if="thumbs[index]" class="file-drop__thumb" :src="thumbs[index]" alt="" />
        <span v-else class="file-drop__thumb file-drop__thumb--icon"><BaseIcon :name="icon" :size="20" /></span>
        <span class="file-drop__name">{{ file.name }}</span>
        <span class="file-drop__size">{{ formatSize(file.size) }}</span>
        <button type="button" class="file-drop__remove" :aria-label="$t('outcome.remove')" @click="$emit('remove', index)">
          <BaseIcon name="close" :size="16" />
        </button>
      </li>
    </ul>
  </div>
</template>

<script>
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import { OUTCOME_TYPE_ICONS } from "@shared/data/outcome-media.js";

export default {
  name: "OutcomeFileDrop",
  components: { BaseIcon },
  props: {
    type: { type: String, required: true },
    files: { type: Array, default: () => [] },
    accept: { type: String, default: "" },
    multiple: { type: Boolean, default: false },
    existingFile: { type: String, default: "" },
    inputId: { type: String, default: "out-files" },
  },
  data: () => ({ dragging: false, thumbs: [] }),
  computed: {
    icon() { return OUTCOME_TYPE_ICONS[this.type] || "article"; },
  },
  watch: {
    files: { immediate: true, handler() { this.refreshThumbs(); } },
  },
  beforeDestroy() { this.revokeThumbs(); },
  methods: {
    refreshThumbs() {
      this.revokeThumbs();
      this.thumbs = this.files.map((file) => (/^image\//.test(file.type) ? URL.createObjectURL(file) : ""));
    },
    revokeThumbs() {
      this.thumbs.forEach((url) => url && URL.revokeObjectURL(url));
      this.thumbs = [];
    },
    onChange(event) {
      const files = Array.from(event.target.files || []);
      event.target.value = "";
      if (files.length) this.$emit("select", files);
    },
    onDrop(event) {
      this.dragging = false;
      const files = Array.from((event.dataTransfer && event.dataTransfer.files) || []);
      if (!files.length) return;
      this.$emit("select", this.multiple ? files : files.slice(0, 1));
    },
    formatSize(bytes) {
      return bytes < 1024 * 1024 ? `${Math.max(1, Math.round(bytes / 1024))} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`;
    },
  },
};
</script>

<style scoped>
.file-drop__input { display: none; }
.file-drop__zone {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.3rem;
  padding: 1.2rem 1rem;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
  background: var(--paper);
  color: var(--ink-secondary);
  text-align: center;
  cursor: pointer;
  transition: border-color 0.18s ease, background 0.18s ease, color 0.18s ease;
}
.file-drop__zone:hover,
.file-drop__zone.is-over {
  border-color: var(--pencil);
  background: var(--accent-soft);
  color: var(--pencil);
}
.file-drop__zone.has-files { padding-block: 0.9rem; }
.file-drop__title {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--ink);
}
.file-drop__hint {
  font-size: 0.78rem;
  line-height: 1.55;
}
.file-drop__existing {
  margin-top: 0.2rem;
  font-size: 0.78rem;
  color: var(--pencil);
  overflow-wrap: anywhere;
}
.file-drop__list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 15rem), 1fr));
  gap: 0.5rem;
  margin: 0.6rem 0 0;
  padding: 0;
  list-style: none;
}
.file-drop__item {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  min-width: 0;
  padding: 0.45rem 0.5rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
}
.file-drop__thumb {
  flex: none;
  width: 2.6rem;
  height: 2.6rem;
  border-radius: 6px;
  object-fit: cover;
}
.file-drop__thumb--icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--accent-soft);
  color: var(--pencil);
}
.file-drop__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 0.82rem;
  color: var(--ink);
}
.file-drop__size {
  flex: none;
  font-size: 0.75rem;
  color: var(--ink-secondary);
}
.file-drop__remove {
  flex: none;
  display: inline-flex;
  padding: 0.3rem;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--ink-secondary);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}
.file-drop__remove:hover {
  background: color-mix(in srgb, var(--danger) 12%, transparent);
  color: var(--danger);
}
</style>
