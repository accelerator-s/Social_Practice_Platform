<!-- 首页展示覆盖层编辑：标题/简介/正文 + 从项目已有图片挑选展示图。
     打开时用项目原文预填，方便管理员在原文基础上改动；改动通过 change 事件上抛给页面。 -->
<template>
  <div class="pde">
    <BaseFormItem :label="$t('admin.mapConfig.displayTitle')">
      <BaseInput v-model="title" :placeholder="project.name" @input="emitChange" />
    </BaseFormItem>

    <BaseFormItem :label="$t('admin.mapConfig.displaySummary')">
      <BaseTextarea v-model="summary" :rows="2" :placeholder="$t('admin.mapConfig.fallbackHint')" @input="emitChange" />
    </BaseFormItem>

    <BaseFormItem :label="$t('admin.mapConfig.displayText')">
      <BaseTextarea v-model="text" :rows="4" :placeholder="$t('admin.mapConfig.fallbackHint')" @input="emitChange" />
      <p class="pde__hint">{{ $t("common.markdown.hint") }}</p>
    </BaseFormItem>

    <div class="pde__images">
      <span class="pde__images-title">{{ $t("admin.mapConfig.imagesTitle") }}</span>
      <BaseEmpty v-if="!project.images.length" :text="$t('admin.mapConfig.noImages')" icon="alert" />
      <ul v-else class="pde__grid">
        <li
          v-for="img in project.images"
          :key="img.id"
          class="pde__tile"
          :class="{ 'is-picked': imageId === img.id }"
          @click="pickImage(img.id)"
        >
          <img class="pde__thumb" :src="img.src" :alt="img.label" />
          <span class="pde__label">{{ img.label }}</span>
          <span v-if="imageId === img.id" class="pde__badge" aria-hidden="true">✓</span>
        </li>
      </ul>
    </div>
  </div>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";

export default {
  name: "ProjectDisplayEditor",
  components: { BaseFormItem, BaseInput, BaseTextarea, BaseEmpty },
  props: {
    project: { type: Object, required: true },
  },
  data() {
    const d = this.project.display || {};
    return {
      title: d.title || this.project.name || "",
      summary: d.summary || this.project.summary || "",
      text: d.text || this.project.text || "",
      imageId: d.imageId || "",
    };
  },
  methods: {
    pickImage(id) {
      this.imageId = this.imageId === id ? "" : id;
      this.emitChange();
    },
    emitChange() {
      this.$emit("change", {
        title: this.title,
        summary: this.summary,
        text: this.text,
        imageId: this.imageId,
      });
    },
  },
};
</script>

<style scoped>
.pde {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  margin-top: 1rem;
  padding-top: 1rem;
  border-top: 1px solid var(--border);
}
.pde__hint {
  margin: 0.35rem 0 0;
  font-size: 0.78rem;
  opacity: 0.6;
}
.pde__images-title {
  font-size: 0.85rem;
  letter-spacing: 0.05em;
}
.pde__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(7rem, 1fr));
  gap: 0.8rem;
  margin-top: 0.8rem;
  list-style: none;
}
.pde__tile {
  position: relative;
  cursor: pointer;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
  transition: border-color 0.2s;
}
.pde__tile.is-picked {
  border-color: var(--pencil);
  box-shadow: 0 0 0 1px var(--pencil);
}
.pde__thumb {
  display: block;
  width: 100%;
  height: 5rem;
  object-fit: cover;
  background: var(--surface);
}
.pde__label {
  display: block;
  padding: 0.35rem 0.5rem;
  font-size: 0.78rem;
  opacity: 0.75;
}
.pde__badge {
  position: absolute;
  top: 0.3rem;
  right: 0.3rem;
  width: 1.3rem;
  height: 1.3rem;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: var(--pencil);
  color: var(--on-accent);
  font-size: 0.8rem;
}
</style>
