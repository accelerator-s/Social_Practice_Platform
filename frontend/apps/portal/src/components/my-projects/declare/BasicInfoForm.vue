<!-- 申报第一步：基础信息。受控组件，字段变更整体回传，校验由页面层负责。 -->
<template>
  <div class="basic-form">
    <BaseFormItem
      :label="$t('portal.myProjectEdit.name')"
      required
      :error="errors.name"
      for-id="declare-name"
    >
      <BaseInput
        id="declare-name"
        :value="value.name"
        :invalid="!!errors.name"
        @input="patch({ name: $event })"
      />
    </BaseFormItem>

    <BaseFormItem :label="$t('portal.myProjectEdit.category')" for-id="declare-category">
      <BaseSelect
        id="declare-category"
        :value="categoryValue"
        :options="categoryOptions"
        @input="patch({ category: Number($event) })"
      />
    </BaseFormItem>

    <BaseFormItem :label="$t('portal.myProjectEdit.school')" for-id="declare-school">
      <BaseInput id="declare-school" :value="value.school" @input="patch({ school: $event })" />
    </BaseFormItem>

    <BaseFormItem :label="$t('portal.myProjectEdit.cover')" for-id="declare-cover">
      <div class="cover-upload" :class="{ 'has-error': !!coverError }">
        <div class="cover-upload__preview">
          <img
            v-if="previewUrl && !previewFailed"
            :src="previewUrl"
            :alt="$t('portal.myProjectEdit.coverPreviewAlt')"
            @error="previewFailed = true"
          />
          <BaseIcon v-else name="image" :size="30" />
        </div>
        <div class="cover-upload__body">
          <p class="cover-upload__hint">{{ $t("portal.myProjectEdit.coverHint") }}</p>
          <label class="cover-upload__button" for="declare-cover">
            <BaseIcon name="image" :size="17" />
            <span>{{ $t("portal.myProjectEdit.chooseCover") }}</span>
          </label>
          <input
            id="declare-cover"
            ref="coverInput"
            class="cover-upload__input"
            type="file"
            accept="image/png,image/jpeg,.png,.jpg,.jpeg"
            @change="onCoverChange"
          />
          <p v-if="selectedFileName" class="cover-upload__name">{{ selectedFileName }}</p>
        </div>
      </div>
      <p v-if="coverError" class="cover-upload__error" role="alert">{{ coverError }}</p>
    </BaseFormItem>

    <BaseFormItem
      :label="$t('portal.myProjectEdit.location')"
      required
      :error="errors.location"
    >
      <p class="basic-form__hint">{{ $t("portal.myProjectEdit.locationHint") }}</p>
      <LocationPicker
        :centroid="value.centroid"
        :province="value.province"
        @change="onLocation"
      />
    </BaseFormItem>
  </div>
</template>

<script>
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import LocationPicker from "../manage/LocationPicker.vue";

export default {
  name: "BasicInfoForm",
  components: { BaseFormItem, BaseIcon, BaseInput, BaseSelect, LocationPicker },
  props: {
    value: { type: Object, required: true },
    errors: { type: Object, default: () => ({}) },
  },
  data() {
    return {
      localPreview: "",
      previewFailed: false,
      coverError: "",
    };
  },
  computed: {
    categoryValue() {
      return String(this.value.category == null ? 0 : this.value.category);
    },
    categoryOptions() {
      return [
        { value: "0", label: this.$t("portal.projectCard.categoryRed") },
        { value: "1", label: this.$t("portal.projectCard.categoryTeaching") },
        { value: "2", label: this.$t("portal.projectCard.categoryEco") },
      ];
    },
    previewUrl() {
      return this.localPreview || this.value.cover || "";
    },
    selectedFileName() {
      return this.value.coverFile ? this.value.coverFile.name : "";
    },
  },
  watch: {
    "value.coverFile"(file) {
      if (!file) {
        this.revokeLocalPreview();
        this.coverError = "";
        if (this.$refs.coverInput) this.$refs.coverInput.value = "";
      }
    },
    "value.cover"() {
      this.previewFailed = false;
    },
  },
  beforeDestroy() {
    this.revokeLocalPreview();
  },
  methods: {
    patch(partial) {
      this.$emit("input", { ...this.value, ...partial });
    },
    onLocation(loc) {
      this.patch({
        centroid: loc.centroid,
        province: loc.province,
        adcode: loc.adcode,
        city: loc.city,
        cityAdcode: loc.cityAdcode,
      });
    },
    onCoverChange(event) {
      this.coverError = "";
      const file = event.target.files && event.target.files[0];
      if (!file) return;
      if (!["image/png", "image/jpeg"].includes(file.type)) {
        event.target.value = "";
        this.coverError = this.$t("portal.myProjectEdit.coverInvalidType");
        return;
      }
      if (file.size > 5 * 1024 * 1024) {
        event.target.value = "";
        this.coverError = this.$t("portal.myProjectEdit.coverTooLarge");
        return;
      }
      this.revokeLocalPreview();
      this.localPreview = URL.createObjectURL(file);
      this.previewFailed = false;
      this.patch({ coverFile: file });
    },
    revokeLocalPreview() {
      if (!this.localPreview) return;
      URL.revokeObjectURL(this.localPreview);
      this.localPreview = "";
    },
  },
};
</script>

<style scoped>
.basic-form {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}
.basic-form__hint {
  font-size: 0.8rem;
  opacity: 0.6;
  line-height: 1.5;
}
.cover-upload {
  display: grid;
  grid-template-columns: 9rem minmax(0, 1fr);
  gap: 1rem;
  align-items: center;
  padding: 0.8rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--paper);
}
.cover-upload.has-error {
  border-color: var(--danger);
}
.cover-upload__preview {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
  color: var(--ink-secondary);
  background: var(--placeholder);
}
.cover-upload__preview img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}
.cover-upload__body {
  min-width: 0;
}
.cover-upload__hint {
  margin-bottom: 0.65rem;
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--ink-secondary);
}
.cover-upload__button {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  min-height: 2.25rem;
  padding: 0.45rem 0.75rem;
  border: 1px solid var(--pencil);
  border-radius: var(--radius-sm);
  color: var(--pencil);
  font-size: 0.85rem;
  cursor: pointer;
}
.cover-upload__button:focus-within {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}
.cover-upload__input {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  clip-path: inset(50%);
  white-space: nowrap;
}
.cover-upload__name {
  margin-top: 0.55rem;
  overflow: hidden;
  font-size: 0.78rem;
  color: var(--ink-secondary);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cover-upload__error {
  margin-top: 0.45rem;
  font-size: 0.8rem;
  color: var(--danger);
}
@media (max-width: 32rem) {
  .cover-upload {
    grid-template-columns: 1fr;
  }
  .cover-upload__preview {
    max-width: 15rem;
  }
}
</style>
