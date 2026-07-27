<!-- 申报第二步：项目简介 + 介绍正文块。块结构对齐 shared/data/schema.js，
     新增仅开放段落/图片两种，已有的重点、小节块仍可编辑不丢数据。 -->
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
      <p v-if="!blocks.length" class="content-form__empty">
        {{ $t("portal.myProjectEdit.noBlocks") }}
      </p>

      <div v-for="(block, i) in blocks" :key="i" class="content-form__block">
        <div class="content-form__block-head">
          <span class="content-form__block-type">{{ blockLabel(block.type) }}</span>
          <span class="content-form__block-tools">
            <button type="button" class="content-form__tool" :disabled="i === 0" @click="move(i, -1)">
              {{ $t("portal.myProjectEdit.moveUp") }}
            </button>
            <button
              type="button"
              class="content-form__tool"
              :disabled="i === blocks.length - 1"
              @click="move(i, 1)"
            >
              {{ $t("portal.myProjectEdit.moveDown") }}
            </button>
            <button type="button" class="content-form__tool is-danger" @click="removeBlock(i)">
              {{ $t("portal.myProjectEdit.removeBlock") }}
            </button>
          </span>
        </div>

        <template v-if="block.type === 'block-image'">
          <BaseInput
            :value="block.url"
            :placeholder="$t('portal.myProjectEdit.imageUrl')"
            @input="updateBlock(i, { url: $event })"
          />
          <BaseInput
            :value="block.alt"
            :placeholder="$t('portal.myProjectEdit.imageAlt')"
            @input="updateBlock(i, { alt: $event })"
          />
        </template>
        <template v-else-if="block.type === 'block-column'">
          <BaseInput
            :value="block.heading"
            :placeholder="$t('portal.myProjectEdit.columnHeading')"
            @input="updateBlock(i, { heading: $event })"
          />
          <BaseTextarea :value="block.text" :rows="3" @input="updateBlock(i, { text: $event })" />
        </template>
        <BaseTextarea
          v-else
          :value="block.text"
          :rows="3"
          @input="updateBlock(i, { text: $event })"
        />
      </div>

      <div class="content-form__adders">
        <BaseButton variant="outline" size="sm" @click="addBlock('block-paragraph')">
          {{ $t("portal.myProjectEdit.addParagraph") }}
        </BaseButton>
        <BaseButton variant="outline" size="sm" @click="addBlock('block-image')">
          {{ $t("portal.myProjectEdit.addImage") }}
        </BaseButton>
      </div>
    </BaseFormItem>
  </div>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";

const BLOCK_LABEL_KEYS = {
  "block-paragraph": "portal.myProjectEdit.blockParagraph",
  "block-image": "portal.myProjectEdit.blockImage",
  "block-highlight": "portal.myProjectEdit.blockHighlight",
  "block-column": "portal.myProjectEdit.blockColumn",
};

export default {
  name: "ContentForm",
  components: { BaseFormItem, BaseInput, BaseTextarea, BaseButton },
  props: {
    // value: { summary, content }，content 为 schema.js 定义的块数组。
    value: { type: Object, required: true },
    errors: { type: Object, default: () => ({}) },
  },
  computed: {
    blocks() {
      return this.value.content || [];
    },
  },
  methods: {
    patch(partial) {
      this.$emit("input", { ...this.value, ...partial });
    },
    blockLabel(type) {
      const key = BLOCK_LABEL_KEYS[type] || BLOCK_LABEL_KEYS["block-paragraph"];
      return this.$t(key);
    },
    updateBlock(i, partial) {
      const content = this.blocks.slice();
      content[i] = { ...content[i], ...partial };
      this.patch({ content });
    },
    move(i, delta) {
      const j = i + delta;
      if (j < 0 || j >= this.blocks.length) return;
      const content = this.blocks.slice();
      const [item] = content.splice(i, 1);
      content.splice(j, 0, item);
      this.patch({ content });
    },
    removeBlock(i) {
      const content = this.blocks.slice();
      content.splice(i, 1);
      this.patch({ content });
    },
    addBlock(type) {
      const block = type === "block-image" ? { type, url: "", alt: "" } : { type, text: "" };
      this.patch({ content: [...this.blocks, block] });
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
.content-form__empty {
  font-size: 0.85rem;
  opacity: 0.6;
}
.content-form__block {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  padding: 0.8rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.content-form__block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.6rem;
}
.content-form__block-type {
  font-size: 0.8rem;
  letter-spacing: 0.05em;
  opacity: 0.75;
}
.content-form__block-tools {
  display: flex;
  gap: 0.6rem;
}
.content-form__tool {
  font-family: inherit;
  font-size: 0.78rem;
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  color: var(--ink);
  opacity: 0.7;
}
.content-form__tool:hover:not(:disabled) {
  opacity: 1;
  color: var(--pencil);
}
.content-form__tool:disabled {
  opacity: 0.3;
  cursor: default;
}
.content-form__tool.is-danger:hover:not(:disabled) {
  color: var(--danger);
}
.content-form__adders {
  display: flex;
  gap: 0.6rem;
  margin-top: 0.2rem;
}
</style>
