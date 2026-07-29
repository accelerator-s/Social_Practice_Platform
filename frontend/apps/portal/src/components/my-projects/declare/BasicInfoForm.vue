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
      <BaseInput
        id="declare-cover"
        :value="value.cover"
        placeholder="https://…"
        @input="patch({ cover: $event })"
      />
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
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import LocationPicker from "../manage/LocationPicker.vue";

export default {
  name: "BasicInfoForm",
  components: { BaseFormItem, BaseInput, BaseSelect, LocationPicker },
  props: {
    value: { type: Object, required: true },
    errors: { type: Object, default: () => ({}) },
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
</style>
