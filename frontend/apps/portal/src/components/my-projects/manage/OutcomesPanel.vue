<template>
  <div class="outcomes">
    <div v-if="canManage" class="outcomes__toolbar">
      <BaseButton variant="outline" size="sm" :disabled="submitting" @click="toggleForm">
        {{ $t("portal.outcomesPanel.submit") }}
      </BaseButton>
    </div>

    <form v-if="showForm" class="outcomes__form" novalidate @submit.prevent="onSubmit">
      <fieldset :disabled="submitting" class="outcomes__fields">
      <div class="outcomes__form-row">
        <BaseFormItem stacked :label="$t('portal.outcomesPanel.fieldTitle')" required for-id="out-title">
          <BaseInput id="out-title" v-model="form.title" maxlength="120" />
        </BaseFormItem>
        <BaseFormItem stacked :label="$t('portal.outcomesPanel.fieldType')" required for-id="out-type">
          <BaseSelect
            id="out-type"
            v-model="form.type"
            :options="typeOptions"
            :placeholder="$t('portal.outcomesPanel.typePlaceholder')"
          />
        </BaseFormItem>
      </div>

      <BaseFormItem stacked :label="$t('portal.outcomesPanel.fieldResource')" required for-id="out-resource">
        <div class="file-picker" :class="{ 'is-disabled': !form.type }">
          <label class="file-picker__button" for="out-resource">
            <BaseIcon name="image" :size="18" />
            <span>{{ $t("portal.outcomesPanel.chooseResource") }}</span>
          </label>
          <input
            id="out-resource"
            ref="resourceInput"
            class="file-picker__input"
            type="file"
            :accept="resourceAccept"
            :disabled="!form.type || submitting"
            @change="onResourceChange"
          />
          <div class="file-picker__copy">
            <strong>{{ resourceName || $t("portal.outcomesPanel.noFile") }}</strong>
            <span>{{ resourceHint }}</span>
          </div>
        </div>
      </BaseFormItem>

      <BaseFormItem stacked :label="$t('portal.outcomesPanel.fieldCover')" for-id="out-cover">
        <div class="cover-picker">
          <div class="cover-picker__preview">
            <img v-if="coverPreview" :src="coverPreview" :alt="$t('portal.outcomesPanel.coverPreviewAlt')" />
            <BaseIcon v-else name="image" :size="28" />
          </div>
          <div>
            <label class="file-picker__button" for="out-cover">
              <BaseIcon name="image" :size="18" />
              <span>{{ $t("portal.outcomesPanel.chooseCover") }}</span>
            </label>
            <input
              id="out-cover"
              ref="coverInput"
              class="file-picker__input"
              type="file"
              accept="image/png,image/jpeg,.png,.jpg,.jpeg"
              :disabled="submitting"
              @change="onCoverChange"
            />
            <p class="cover-picker__hint">
              {{ coverName || $t("portal.outcomesPanel.coverHint") }}
            </p>
          </div>
        </div>
      </BaseFormItem>

      <BaseFormItem stacked :label="$t('portal.outcomesPanel.fieldDescription')" for-id="out-desc">
        <BaseTextarea id="out-desc" v-model="form.description" :rows="4" maxlength="2000" />
      </BaseFormItem>

      <div v-if="uploadProgress > 0" class="outcomes__progress" aria-live="polite">
        <div class="outcomes__progress-track">
          <span :style="{ width: uploadProgress + '%' }"></span>
        </div>
        <span>{{ $t("portal.outcomesPanel.uploadProgress", { n: uploadProgress }) }}</span>
      </div>
      <div class="outcomes__form-actions">
        <BaseButton type="submit" size="sm" :loading="submitting">
          {{ editingOutcomeId ? $t("portal.outcomesPanel.resubmit") : $t("portal.outcomesPanel.submitConfirm") }}
        </BaseButton>
        <BaseButton variant="outline" size="sm" :disabled="submitting" @click="closeForm">
          {{ $t("portal.outcomesPanel.cancel") }}
        </BaseButton>
      </div>
      </fieldset>
    </form>

    <BaseEmpty v-if="!outcomes.length" :text="$t('portal.outcomesPanel.empty')" icon="image" />
    <ul v-else class="outcomes__list">
      <li v-for="outcome in outcomes" :key="outcome.id" class="outcomes__item">
        <div class="outcomes__identity">
          <span class="outcomes__title">{{ outcome.title }}</span>
          <span class="outcomes__meta">
            {{ typeLabel(outcome.type) }}
            <template v-if="outcome.originalFileName"> · {{ outcome.originalFileName }}</template>
            <template v-if="outcome.fileSize"> · {{ formatSize(outcome.fileSize) }}</template>
          </span>
          <span v-if="outcome.reviewNote" class="outcomes__review-note">{{ outcome.reviewNote }}</span>
        </div>
        <StatusTag :status="outcome.status" />
        <a v-if="outcome.url" class="text-link" :href="outcome.url" target="_blank" rel="noopener">{{ $t("portal.outcomesPanel.viewFile") }}</a>
        <BaseButton
          v-if="canManage && outcome.canResubmit"
          variant="outline"
          size="sm"
          :disabled="submitting"
          @click="startResubmit(outcome)"
        >
          {{ $t("portal.outcomesPanel.resubmit") }}
        </BaseButton>
      </li>
    </ul>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import StatusTag from "../shell/StatusTag.vue";

const TYPE_CONFIG = {
  image: { label: "typeImage", accept: "image/png,image/jpeg,.png,.jpg,.jpeg", max: 10 },
  video: { label: "typeVideo", accept: "video/mp4,.mp4", max: 100 },
  article: { label: "typeArticle", accept: "application/pdf,.pdf", max: 20 },
};

function emptyForm() {
  return { title: "", type: "", description: "", resourceFile: null, coverFile: null };
}

function hasExtension(file, extensions) {
  const name = String(file && file.name || "").toLowerCase();
  return extensions.some((extension) => name.endsWith(extension));
}

export default {
  name: "OutcomesPanel",
  components: {
    BaseButton,
    BaseEmpty,
    BaseIcon,
    BaseFormItem,
    BaseInput,
    BaseSelect,
    BaseTextarea,
    StatusTag,
  },
  props: {
    outcomes: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
  },
  data() {
    return {
      showForm: false,
      form: emptyForm(),
      formError: "",
      submitting: false,
      editingOutcomeId: null,
      existingResourceName: "",
      existingCover: "",
      localCoverPreview: "",
      uploadProgress: 0,
    };
  },
  computed: {
    typeOptions() {
      return Object.keys(TYPE_CONFIG).map((value) => ({
        value,
        label: this.$t(`portal.outcomesPanel.${TYPE_CONFIG[value].label}`),
      }));
    },
    resourceAccept() {
      return TYPE_CONFIG[this.form.type] ? TYPE_CONFIG[this.form.type].accept : "";
    },
    resourceHint() {
      if (!this.form.type) return this.$t("portal.outcomesPanel.selectTypeFirst");
      return this.$t(`portal.outcomesPanel.${this.form.type}FileHint`);
    },
    resourceName() {
      return this.form.resourceFile ? this.form.resourceFile.name : this.existingResourceName;
    },
    coverName() {
      return this.form.coverFile ? this.form.coverFile.name : "";
    },
    coverPreview() {
      return this.localCoverPreview || this.existingCover;
    },
  },
  watch: {
    "form.type"(next, previous) {
      if (previous && next !== previous) this.clearResource();
    },
  },
  beforeDestroy() {
    this.revokeCoverPreview();
  },
  methods: {
    typeLabel(type) {
      const config = TYPE_CONFIG[type];
      return config
        ? this.$t(`portal.outcomesPanel.${config.label}`)
        : this.$t("portal.outcomesPanel.typeDefault");
    },
    toggleForm() {
      if (this.submitting) return;
      if (this.showForm && !this.editingOutcomeId) {
        this.closeForm();
        return;
      }
      this.resetForm();
      this.showForm = true;
    },
    startResubmit(outcome) {
      if (this.submitting) return;
      this.resetForm();
      this.showForm = true;
      this.editingOutcomeId = outcome.id;
      this.existingResourceName = outcome.originalFileName || "";
      this.existingCover = outcome.cover || "";
      this.form = {
        title: outcome.title || "",
        type: outcome.type || "",
        description: outcome.description || "",
        resourceFile: null,
        coverFile: null,
      };
    },
    closeForm() {
      if (this.submitting) return;
      this.resetForm();
      this.showForm = false;
    },
    resetForm() {
      this.revokeCoverPreview();
      this.form = emptyForm();
      this.formError = "";
      this.editingOutcomeId = null;
      this.existingResourceName = "";
      this.existingCover = "";
      this.uploadProgress = 0;
      if (this.$refs.resourceInput) this.$refs.resourceInput.value = "";
      if (this.$refs.coverInput) this.$refs.coverInput.value = "";
    },
    clearResource() {
      this.form.resourceFile = null;
      this.existingResourceName = "";
      if (this.$refs.resourceInput) this.$refs.resourceInput.value = "";
    },
    onResourceChange(event) {
      const file = event.target.files && event.target.files[0];
      if (!file) return;
      this.clearResource();
      const config = TYPE_CONFIG[this.form.type];
      if (!config || !this.validResourceType(file, this.form.type)) {
        event.target.value = "";
        this.formError = this.$notify(this.$t("portal.outcomesPanel.invalidResourceType"));
        return;
      }
      if (file.size > config.max * 1024 * 1024) {
        event.target.value = "";
        this.formError = this.$notify(this.$t("portal.outcomesPanel.fileTooLarge", { n: config.max }));
        return;
      }
      this.form.resourceFile = file;
      this.formError = "";
    },
    validResourceType(file, type) {
      if (type === "image") {
        return ["image/png", "image/jpeg", ""].includes(file.type)
          && hasExtension(file, [".png", ".jpg", ".jpeg"]);
      }
      if (type === "article") {
        return ["application/pdf", ""].includes(file.type) && hasExtension(file, [".pdf"]);
      }
      return ["video/mp4", ""].includes(file.type) && hasExtension(file, [".mp4"]);
    },
    onCoverChange(event) {
      const file = event.target.files && event.target.files[0];
      if (!file) return;
      this.form.coverFile = null;
      this.revokeCoverPreview();
      const valid = ["image/png", "image/jpeg", ""].includes(file.type)
        && hasExtension(file, [".png", ".jpg", ".jpeg"]);
      if (!valid) {
        event.target.value = "";
        this.formError = this.$notify(this.$t("portal.outcomesPanel.invalidCoverType"));
        return;
      }
      if (file.size > 5 * 1024 * 1024) {
        event.target.value = "";
        this.formError = this.$notify(this.$t("portal.outcomesPanel.coverTooLarge"));
        return;
      }
      this.revokeCoverPreview();
      this.localCoverPreview = URL.createObjectURL(file);
      this.form.coverFile = file;
      this.formError = "";
    },
    revokeCoverPreview() {
      if (!this.localCoverPreview) return;
      URL.revokeObjectURL(this.localCoverPreview);
      this.localCoverPreview = "";
    },
    onSubmit() {
      if (this.submitting) return;
      if (!this.form.title.trim() || !this.form.type) {
        this.formError = this.$notify(this.$t("portal.outcomesPanel.requiredHint"));
        return;
      }
      if (!this.form.resourceFile && !this.existingResourceName) {
        this.formError = this.$notify(this.$t("portal.outcomesPanel.resourceRequired"));
        return;
      }
      this.formError = "";
      this.submitting = true;
      this.uploadProgress = 0;
      const done = (error) => {
        this.submitting = false;
        if (error) {
          this.formError = this.$notify(error.message || String(error));
          return;
        }
        this.closeForm();
      };
      const progress = (value) => { this.uploadProgress = value; };
      const payload = { ...this.form };
      if (this.editingOutcomeId) {
        this.$emit("resubmit", this.editingOutcomeId, payload, done, progress);
      } else {
        this.$emit("submit", payload, done, progress);
      }
    },
    formatSize(bytes) {
      if (!bytes) return "";
      if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
      return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
    },
  },
};
</script>

<style scoped>
.outcomes__fields { border: 0; min-width: 0; }
.outcomes__toolbar { display: flex; justify-content: flex-end; margin-bottom: 0.8rem; }
.outcomes__form {
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
  padding: 1rem;
  margin-bottom: 1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.outcomes__form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 0.8rem; }
.file-picker, .cover-picker { display: flex; align-items: center; gap: 0.9rem; }
.file-picker {
  min-height: 4.3rem;
  padding: 0.75rem;
  border: 1px dashed color-mix(in srgb, var(--pencil) 32%, var(--border));
  border-radius: 6px;
  background: color-mix(in srgb, var(--surface) 92%, var(--pencil));
}
.file-picker.is-disabled { opacity: 0.58; }
.file-picker__button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.4rem;
  min-height: 2.25rem;
  padding: 0.42rem 1rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  color: var(--ink);
  font-size: 0.875rem;
  cursor: pointer;
}
.file-picker.is-disabled .file-picker__button { pointer-events: none; }
.file-picker__input { position: absolute; width: 1px; height: 1px; opacity: 0; pointer-events: none; }
.file-picker__copy { display: flex; min-width: 0; flex-direction: column; gap: 0.2rem; }
.file-picker__copy strong { overflow: hidden; font-size: 0.95rem; font-weight: 600; color: var(--ink); text-overflow: ellipsis; white-space: nowrap; }
.file-picker__copy span, .cover-picker__hint { font-size: 0.8rem; color: var(--ink-secondary); }
.cover-picker__preview {
  display: flex;
  width: 6rem;
  aspect-ratio: 16 / 10;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--placeholder);
  color: var(--ink-secondary);
}
.cover-picker__preview img { width: 100%; height: 100%; object-fit: cover; }
.cover-picker__hint { margin-top: 0.4rem; overflow-wrap: anywhere; }
.outcomes__progress { display: flex; align-items: center; gap: 0.7rem; font-size: 0.8rem; }
.outcomes__progress-track { height: 0.35rem; flex: 1; overflow: hidden; border-radius: 3px; background: var(--border); }
.outcomes__progress-track span { display: block; height: 100%; background: var(--pencil); transition: width 0.15s ease; }
.outcomes__form-actions { display: flex; gap: 0.6rem; }
.outcomes__error { font-size: 0.85rem; color: var(--danger); }
.outcomes__list { display: flex; flex-direction: column; gap: 0.7rem; list-style: none; }
.outcomes__item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.outcomes__identity { display: flex; min-width: 0; flex: 1; flex-direction: column; }
.outcomes__title { font-size: 0.95rem; font-weight: 600; line-height: 1.5; color: var(--ink); }
.outcomes__meta { font-size: 0.8rem; line-height: 1.5; color: var(--ink-secondary); overflow-wrap: anywhere; }
.outcomes__review-note { margin-top: 0.35rem; font-size: 0.85rem; color: var(--danger); }
@media (max-width: 48rem) {
  .outcomes__form-row { grid-template-columns: 1fr; }
  .file-picker { align-items: flex-start; flex-direction: column; }
  .file-picker__copy { width: 100%; }
}
</style>
