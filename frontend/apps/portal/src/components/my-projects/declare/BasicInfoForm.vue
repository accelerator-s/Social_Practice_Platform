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

    <BaseFormItem
      :label="$t('portal.myProjectEdit.category')"
      :error="errors.category"
      for-id="declare-category"
    >
      <BaseSelect
        id="declare-category"
        :value="categoryValue"
        :options="categoryOptions"
        :invalid="!!errors.category"
        @input="onCategoryChange"
      />
      <BaseInput
        v-if="isCustomCategory"
        id="declare-custom-category"
        class="basic-form__custom-category"
        :value="value.categoryName"
        :placeholder="$t('portal.myProjectEdit.customCategoryPlaceholder')"
        :invalid="!!errors.category"
        @input="patch({ categoryName: $event })"
      />
    </BaseFormItem>

    <BaseFormItem :label="$t('portal.myProjectEdit.school')" for-id="declare-school">
      <BaseInput
        id="declare-school"
        :value="value.school"
        :disabled="isCreate"
        @input="patch({ school: $event })"
      />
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
      <ul v-if="locations.length" class="basic-form__locations">
        <li v-for="(loc, i) in locations" :key="i" class="basic-form__location">
          <span class="basic-form__location-text">{{ locationLabel(loc) }}</span>
          <button
            type="button"
            class="basic-form__location-remove"
            @click="removeLocation(i)"
          >
            {{ $t("portal.myProjectEdit.removeLocation") }}
          </button>
        </li>
      </ul>
      <p v-else class="basic-form__hint">{{ $t("portal.myProjectEdit.locationsEmpty") }}</p>

      <p class="basic-form__hint">{{ $t("portal.myProjectEdit.locationHint") }}</p>
      <LocationPicker ref="picker" @change="pendingLocation = $event" />
      <div class="basic-form__location-actions">
        <button
          type="button"
          class="basic-form__location-add"
          :disabled="!pendingLocation || atLocationLimit"
          @click="addLocation"
        >
          {{ $t("portal.myProjectEdit.addLocation") }}
        </button>
        <span v-if="atLocationLimit" class="basic-form__hint">
          {{ $t("portal.myProjectEdit.locationLimit", { max: maxLocations }) }}
        </span>
      </div>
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
    isCreate: { type: Boolean, default: false },
  },
  data() {
    return {
      localPreview: "",
      previewFailed: false,
      coverError: "",
      pendingLocation: null,
      maxLocations: 10,
    };
  },
  computed: {
    locations() {
      return Array.isArray(this.value.locations) ? this.value.locations : [];
    },
    atLocationLimit() {
      return this.locations.length >= this.maxLocations;
    },
    categoryValue() {
      return this.isCustomCategory
        ? "custom"
        : String(this.value.category == null ? 0 : this.value.category);
    },
    isCustomCategory() {
      return Number(this.value.category) === 9 || !!this.value.categoryName;
    },
    categoryOptions() {
      return [
        ...Array.from({ length: 9 }, (_, index) => ({
          value: String(index),
          label: this.$t(`portal.myProjectEdit.categoryOption${index}`),
        })),
        { value: "custom", label: this.$t("portal.myProjectEdit.categoryCustom") },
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
    "value.coverFile": {
      immediate: true,
      handler(file) {
        this.revokeLocalPreview();
        this.localPreview = file ? URL.createObjectURL(file) : "";
        this.previewFailed = false;
        this.coverError = "";
        if (!file && this.$refs.coverInput) this.$refs.coverInput.value = "";
      },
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
    onCategoryChange(selected) {
      if (selected === "custom") {
        this.patch({ category: 9, categoryName: this.value.categoryName || "" });
        return;
      }
      this.patch({ category: Number(selected), categoryName: "" });
    },
    locationLabel(loc) {
      const base = loc.city || loc.province || "";
      return [base, loc.address].filter(Boolean).join(" · ");
    },
    addLocation() {
      const loc = this.pendingLocation;
      if (!loc || this.atLocationLimit) return;
      this.patch({
        locations: [
          ...this.locations,
          {
            province: loc.province,
            adcode: loc.adcode,
            city: loc.city,
            cityAdcode: loc.cityAdcode,
            address: loc.address || "",
            centroid: loc.centroid,
          },
        ],
      });
      this.pendingLocation = null;
      if (this.$refs.picker) this.$refs.picker.clear();
    },
    removeLocation(index) {
      this.patch({ locations: this.locations.filter((_, i) => i !== index) });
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
.basic-form__custom-category {
  margin-top: 0.65rem;
}
.basic-form__locations {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  margin-bottom: 0.6rem;
  list-style: none;
}
.basic-form__location {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  padding: 0.5rem 0.75rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--paper);
  font-size: 0.85rem;
}
.basic-form__location-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.basic-form__location-remove {
  flex: none;
  padding: 0.2rem 0.55rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink-secondary);
  font: inherit;
  font-size: 0.78rem;
  cursor: pointer;
  transition: border-color 0.18s ease, color 0.18s ease;
}
.basic-form__location-remove:hover {
  border-color: var(--danger);
  color: var(--danger);
}
.basic-form__location-actions {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  margin-top: 0.6rem;
}
.basic-form__location-add {
  display: inline-flex;
  align-items: center;
  min-height: 2.25rem;
  padding: 0.45rem 0.75rem;
  border: 1px solid var(--pencil);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--pencil);
  font: inherit;
  font-size: 0.85rem;
  cursor: pointer;
  transition: background-color 0.18s ease, color 0.18s ease, transform 0.16s ease;
}
.basic-form__location-add:hover:not(:disabled) {
  background: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-1px);
}
.basic-form__location-add:active:not(:disabled) {
  transform: translateY(1px);
}
.basic-form__location-add:disabled {
  opacity: 0.45;
  cursor: not-allowed;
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
  background: transparent;
  color: var(--pencil);
  font-size: 0.85rem;
  cursor: pointer;
  transition: background-color 0.18s ease, color 0.18s ease, transform 0.16s ease;
}
.cover-upload__button:hover {
  background: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-1px);
}
.cover-upload__button:active {
  transform: translateY(1px);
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
