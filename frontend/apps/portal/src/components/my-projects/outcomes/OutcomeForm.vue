<!-- 成果提交表单：先选类型，再给内容，最后补标题分类说明；右侧同步展示成果库里的卡片样子。
     提交与重新提交共用，事件契约和原面板一致：submit(payload, done, progress) / resubmit(id, ...)。 -->
<template>
  <form class="out-form" novalidate @submit.prevent="onSubmit">
    <div class="out-form__head">
      <h4>{{ $t(editingId ? 'outcome.formEdit' : 'outcome.formNew') }}</h4>
      <p v-if="reviewNote" class="out-form__note">{{ $t('outcome.rejectedNote', { note: reviewNote }) }}</p>
    </div>
    <div v-if="savedDraft" class="out-form__draft">
      <span>{{ $t('outcome.foundDraft', { time: new Date(savedDraft.time).toLocaleString() }) }}</span>
      <BaseButton size="sm" @click="restoreDraft">{{ $t('outcome.recover') }}</BaseButton>
      <BaseButton variant="outline" size="sm" @click="$emit('close')">{{ $t('outcome.cancel') }}</BaseButton>
      <BaseButton variant="outline" size="sm" @click="discardSaved">{{ $t('outcome.removeDraft') }}</BaseButton>
    </div>
    <div v-else-if="draftState" class="out-form__draft" role="status">{{ $t('outcome.' + draftState) }}</div>
    <fieldset :disabled="submitting || checkingDraft || !!savedDraft" class="out-form__layout">
      <div class="out-form__fields">
        <section class="out-form__step">
          <span class="out-form__step-label"><b>1</b>{{ $t('outcome.type') }}</span>
          <OutcomeTypePicker input-id="out-type" :value="form.type" @input="changeType" />
        </section>

        <section class="out-form__step">
          <span class="out-form__step-label"><b>2</b>{{ $t(contentLabelKey) }}</span>
          <template v-if="form.type === 'text'">
            <MarkdownEditor v-model="form.content" :label="$t('outcome.body')" :rows="12" />
            <p class="out-form__hint">{{ $t('outcome.bodyHint') }}</p>
          </template>
          <template v-else-if="form.type === 'link'">
            <BaseInput id="out-url" v-model.trim="form.url" type="url" placeholder="https://" maxlength="500" />
            <p class="out-form__hint">{{ $t('outcome.urlHint') }}</p>
          </template>
          <OutcomeFileDrop
            v-else
            :type="form.type"
            :files="form.resourceFiles"
            :accept="accept"
            :multiple="!editingId"
            :existing-file="existingFile"
            @select="selectFiles"
            @remove="removeFile"
          />
        </section>

        <section class="out-form__step">
          <span class="out-form__step-label"><b>3</b>{{ $t('outcome.details') }}</span>
          <div class="out-form__row">
            <BaseFormItem stacked :label="$t('outcome.title')" :required="!isBatch" for-id="out-title">
              <BaseInput id="out-title" v-model="form.title" @input="automaticTitle = false" maxlength="120" :disabled="isBatch" :placeholder="isBatch ? $t('outcome.batchTitle') : ''" />
            </BaseFormItem>
            <BaseFormItem stacked :label="$t('outcome.category')" for-id="out-category">
              <BaseSelect id="out-category" v-model="form.categoryId" :options="categoryOptions" :disabled="categoriesError" />
            </BaseFormItem>
          </div>
          <BaseFormItem v-if="coverAllowed" stacked :label="$t('outcome.cover')" for-id="out-cover">
            <div class="out-form__cover">
              <BaseButton variant="outline" size="sm" @click="$refs.cover.click()">
                <BaseIcon name="image" :size="16" /> {{ $t(coverFile ? 'outcome.changeCover' : 'portal.outcomesPanel.chooseCover') }}
              </BaseButton>
              <span v-if="coverFile" class="out-form__hint">{{ coverFile.name }}</span>
              <input id="out-cover" ref="cover" class="out-form__file-input" type="file" accept=".jpg,.jpeg,.png" @change="selectCover" />
            </div>
          </BaseFormItem>
          <BaseFormItem stacked :label="$t('outcome.description')" for-id="out-description">
            <BaseTextarea id="out-description" v-model="form.description" :rows="3" maxlength="2000" />
          </BaseFormItem>
        </section>
      </div>

      <aside class="out-form__aside">
        <OutcomeCardPreview
          :type="form.type"
          :title="isBatch ? form.resourceFiles[0].name : form.title"
          :description="form.description"
          :content="form.content"
          :category-name="categoryName"
          :thumbnail="previewThumb"
          :batch-count="form.resourceFiles.length"
        />
        <p class="out-form__hint">{{ $t('outcome.reviewHint') }}</p>
      </aside>

      <div class="out-form__footer">
        <div v-if="submitting" class="out-form__progress" role="status">
          <progress :value="uploadProgress" max="100"></progress> {{ uploadProgress === 100 ? $t('outcome.processing') : $t('outcome.progress', { n: uploadProgress }) }}
        </div>
        <p v-if="formError" class="out-form__error" role="alert">{{ formError }}</p>
        <div class="out-form__actions">
          <BaseButton type="submit" size="sm" :loading="submitting">{{ submitLabel }}</BaseButton>
          <BaseButton variant="outline" size="sm" :disabled="submitting" @click="$emit('close')">{{ $t('outcome.cancel') }}</BaseButton>
        </div>
      </div>
    </fieldset>
  </form>
</template>

<script>
import outcomeDraft from "./outcome-draft.js";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import MarkdownEditor from "@shared/components/markdown/MarkdownEditor.vue";
import { safeOutcomeUrl } from "@shared/data/outcome-media.js";
import OutcomeTypePicker from "./OutcomeTypePicker.vue";
import OutcomeFileDrop from "./OutcomeFileDrop.vue";
import OutcomeCardPreview from "./OutcomeCardPreview.vue";

const CONFIG = {
  image: { accept: ".png,.jpg,.jpeg", max: 10 },
  video: { accept: ".mp4", max: 100 },
  article: { accept: ".pdf,.doc,.docx", max: 20 },
};
const blank = () => ({ title: "", type: "image", categoryId: "", content: "", url: "", description: "", resourceFiles: [], coverFile: null });

export default {
  name: "OutcomeForm",
  mixins: [outcomeDraft],
  components: { BaseButton, BaseIcon, BaseFormItem, BaseInput, BaseSelect, BaseTextarea, MarkdownEditor, OutcomeTypePicker, OutcomeFileDrop, OutcomeCardPreview },
  props: {
    // 传入时为重新提交被驳回的成果。
    item: { type: Object, default: null },
    categories: { type: Array, default: () => [] },
    categoriesError: { type: Boolean, default: false },
  },
  data() {
    const item = this.item;
    const form = item
      ? { ...blank(), title: item.title, type: item.type, categoryId: item.category ? item.category.id : "", content: item.content || "", url: item.type === "link" ? item.url : "", description: item.description || "" }
      : blank();
    return {
      form,
      initialForm: { ...form },
      automaticTitle: !item,
      editingId: item ? item.id : null,
      existingFile: item ? item.originalFileName || "" : "",
      existingCover: item ? safeOutcomeUrl(item.cover) : "",
      reviewNote: item ? item.reviewNote || "" : "",
      coverPreview: "",
      imagePreview: "",
      submitting: false,
      uploadProgress: 0,
      formError: "",
    };
  },
  computed: {
    dirty() {
      return this.form.resourceFiles.length > 0 || !!this.coverFile ||
        ["type", "title", "description", "categoryId", "content", "url"].some(key => this.form[key] !== this.initialForm[key]);
    },
    accept() { return CONFIG[this.form.type] ? CONFIG[this.form.type].accept : ""; },
    isBatch() { return this.form.resourceFiles.length > 1; },
    coverFile() { return this.form.coverFile; },
    // 图片成果本身就是封面；批量提交统一用默认封面。
    coverAllowed() { return this.form.type !== "image" && !this.isBatch; },
    categoryOptions() { return [{ value: "", label: this.$t("outcome.uncategorized") }, ...this.categories.map((c) => ({ value: c.id, label: c.name }))]; },
    categoryName() {
      const found = this.categories.find((c) => c.id === this.form.categoryId);
      return found ? found.name : "";
    },
    contentLabelKey() {
      if (this.form.type === "text") return "outcome.body";
      if (this.form.type === "link") return "outcome.url";
      return "portal.outcomesPanel.fieldResource";
    },
    previewThumb() {
      if (this.form.type === "image") return this.imagePreview || (this.form.resourceFiles.length || this.form.type !== this.initialForm.type ? "" : this.existingCover);
      return this.coverAllowed ? this.coverPreview || (this.form.type === this.initialForm.type ? this.existingCover : "") : "";
    },
    submitLabel() {
      if (this.editingId) return this.$t("outcome.resubmit");
      return this.isBatch ? this.$t("outcome.submitBatch", { n: this.form.resourceFiles.length }) : this.$t("outcome.submit");
    },
  },
  mounted() { window.addEventListener("beforeunload", this.onBeforeUnload); },
  beforeDestroy() {
    window.removeEventListener("beforeunload", this.onBeforeUnload);
    this.revoke("coverPreview");
    this.revoke("imagePreview");
  },
  methods: {
    async discardSaved() {
      if (await this.$confirm(this.$t("outcome.removeConfirm"))) await this.clearDraft();
    },
    onBeforeUnload(event) {
      if (!this.submitting && (!this.dirty || this.draftState === "draftSaved")) return;
      event.preventDefault();
      event.returnValue = "";
    },
    revoke(key) {
      if (this[key]) URL.revokeObjectURL(this[key]);
      this[key] = "";
    },
    changeType(type) {
      if (type === this.form.type) return;
      this.form.type = type;
      this.form.resourceFiles = [];
      this.existingFile = this.item && type === this.item.type ? this.item.originalFileName || "" : "";
      if (this.automaticTitle) this.form.title = "";
      this.formError = "";
      this.revoke("imagePreview");
      if (type === "image") { this.form.coverFile = null; this.revoke("coverPreview"); }
    },
    syncImagePreview() {
      this.revoke("imagePreview");
      const first = this.form.resourceFiles[0];
      if (this.form.type === "image" && first) this.imagePreview = URL.createObjectURL(first);
    },
    syncTitle() {
      if (!this.automaticTitle) return;
      const files = this.form.resourceFiles;
      this.form.title = files.length === 1 ? files[0].name.replace(/\.[^.]+$/, "").slice(0, 120) : "";
    },
    removeFile(index) {
      this.form.resourceFiles.splice(index, 1);
      this.formError = "";
      this.syncTitle();
      this.syncImagePreview();
    },
    selectFiles(files) {
      if (this.submitting || this.checkingDraft || this.savedDraft) return;
      const config = CONFIG[this.form.type];
      const next = this.editingId ? files.slice(0, 1) : [...this.form.resourceFiles, ...files];
      if (next.length > 20 || next.reduce((n, f) => n + f.size, 0) > 100 * 1024 * 1024) { this.formError = this.$t("outcome.batchLimit"); return; }
      const seen = new Set();
      for (const file of next) {
        const key = JSON.stringify([file.name, file.size, file.lastModified]);
        const reason = !file.size ? "emptyFile" :
          !config.accept.split(",").some(ext => file.name.toLowerCase().endsWith(ext)) ? "wrongFormat" :
          file.size > config.max * 1024 * 1024 ? "tooLarge" : seen.has(key) ? "duplicateFile" : "";
        if (reason) {
          this.formError = this.$t("outcome." + reason, { name: file.name, max: config.max, formats: config.accept });
          return;
        }
        seen.add(key);
      }
      this.form.resourceFiles = next;
      this.syncTitle();
      if (next.length > 1) { this.form.coverFile = null; this.revoke("coverPreview"); }
      this.syncImagePreview();
      this.formError = "";
    },
    selectCover(event) {
      const file = event.target.files[0];
      event.target.value = "";
      if (!file) return;
      if (!/\.(png|jpe?g)$/i.test(file.name) || !file.size || file.size > 5 * 1024 * 1024) { this.formError = this.$t("outcome.badFileNamed", { name: file.name }); return; }
      this.revoke("coverPreview");
      this.form.coverFile = file;
      this.coverPreview = URL.createObjectURL(file);
      this.formError = "";
    },
    validate() {
      if (this.form.categoryId && !this.categories.some(c => c.id === this.form.categoryId)) return "outcome.missingDraftCategory";
      if (CONFIG[this.form.type] && !this.form.resourceFiles.length && !this.existingFile) return "outcome.fileRequired";
      if (this.form.type === "text" && (!this.form.content.trim() || this.form.content.length > 100000)) return "outcome.bodyRequired";
      if (this.form.type === "link" && !/^https?:\/\//i.test(safeOutcomeUrl(this.form.url))) return "outcome.urlRequired";
      if (!this.isBatch && !this.form.title.trim()) return "portal.outcomesPanel.requiredHint";
      return "";
    },
    onSubmit() {
      if (this.submitting || this.checkingDraft || this.savedDraft) return;
      const invalid = this.validate();
      if (invalid) { this.formError = this.$t(invalid); return; }
      this.formError = "";
      this.submitting = true;
      this.uploadProgress = 0;
      // 批量时后端按文件名逐个命名，这里的标题只用于通过必填校验。
      const title = this.isBatch ? this.form.resourceFiles[0].name.slice(0, 120) : this.form.title;
      const payload = { ...this.form, title, revision: this.item?.revision, coverFile: this.coverAllowed ? this.form.coverFile : null, resourceFile: this.form.resourceFiles[0] || null };
      const done = async (error) => {
        if (error) {
          this.submitting = false;
          const fallback = { 413: "batchLimit", 429: "rateLimited" }[error.status];
          this.formError = error.body?.message || (fallback ? this.$t("outcome." + fallback) :
            !error.status ? this.$t("outcome.connectionFailed") : error.message || String(error));
          return;
        }
        this.finishedDraft = true;
        await this.clearDraft();
        this.submitting = false;
        this.$emit("done", this.editingId ? 1 : Math.max(1, this.form.resourceFiles.length));
      };
      const progress = (n) => { this.uploadProgress = n; };
      if (this.editingId) this.$emit("resubmit", this.editingId, payload, done, progress);
      else this.$emit("submit", payload, done, progress);
    },
  },
};
</script>

<style scoped>
.out-form__draft { display: flex; align-items: center; gap: .6rem; flex-wrap: wrap; font-size: .84rem; color: var(--ink-secondary); margin: .6rem 0; }
.out-form {
  margin-bottom: 1rem;
  padding: 1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.out-form__head { margin-bottom: 0.9rem; }
.out-form__head h4 { margin: 0; font-size: 1rem; font-weight: 600; color: var(--ink); }
.out-form__note {
  margin-top: 0.5rem;
  padding: 0.5rem 0.7rem;
  border-left: 3px solid var(--danger);
  background: color-mix(in srgb, var(--danger) 8%, transparent);
  font-size: 0.82rem;
  color: var(--ink);
}
.out-form__layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 16rem;
  gap: 1rem 1.25rem;
  margin: 0;
  padding: 0;
  border: 0;
  min-width: 0;
}
.out-form__fields { display: flex; flex-direction: column; gap: 1.1rem; min-width: 0; }
.out-form__step { display: flex; flex-direction: column; gap: 0.55rem; min-width: 0; }
.out-form__step-label {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--ink);
}
.out-form__step-label b {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.3rem;
  height: 1.3rem;
  border-radius: 50%;
  background: var(--accent-soft);
  color: var(--pencil);
  font-size: 0.72rem;
}
.out-form__row { display: grid; grid-template-columns: 1fr 1fr; gap: 0.8rem; }
.out-form__cover { display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap; }
.out-form__file-input { display: none; }
.out-form__aside {
  position: sticky;
  top: calc(var(--page-content-top, 4.5rem) + 0.5rem);
  align-self: start;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}
.out-form__hint { font-size: 0.78rem; line-height: 1.6; color: var(--ink-secondary); overflow-wrap: anywhere; }
.out-form__footer { grid-column: 1 / -1; display: flex; flex-direction: column; gap: 0.6rem; }
.out-form__actions { display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap; }
.out-form__error { font-size: 0.85rem; color: var(--danger); }
.out-form__progress { display: flex; align-items: center; gap: 0.8rem; font-size: 0.85rem; }
.out-form__progress progress { flex: 1; accent-color: var(--pencil); }
@media (max-width: 48rem) {
  .out-form__layout { grid-template-columns: 1fr; }
  .out-form__row { grid-template-columns: 1fr; }
  .out-form__aside { position: static; max-width: 18rem; }
}
</style>
