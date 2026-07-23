<template>
  <div class="outcomes">
    <div v-if="canManage" class="outcomes__toolbar">
      <BaseButton variant="outline" size="sm" @click="toggleForm">
        {{ $t("portal.outcomesPanel.submit") }}
      </BaseButton>
    </div>

    <form v-if="showForm" class="outcomes__form" novalidate @submit.prevent="onSubmit">
      <BaseFormItem :label="$t('portal.outcomesPanel.fieldTitle')" required for-id="out-title">
        <BaseInput id="out-title" v-model="form.title" maxlength="120" />
      </BaseFormItem>
      <div class="outcomes__form-row">
        <BaseFormItem :label="$t('portal.outcomesPanel.fieldType')" required for-id="out-type">
          <BaseSelect
            id="out-type"
            v-model="form.type"
            :options="typeOptions"
            :placeholder="$t('portal.outcomesPanel.typePlaceholder')"
          />
        </BaseFormItem>
        <BaseFormItem :label="$t('portal.outcomesPanel.fieldUrl')" required for-id="out-url">
          <BaseInput id="out-url" v-model="form.url" maxlength="500" />
        </BaseFormItem>
      </div>
      <BaseFormItem :label="$t('portal.outcomesPanel.fieldCover')" for-id="out-cover">
        <BaseInput id="out-cover" v-model="form.cover" maxlength="500" />
      </BaseFormItem>
      <BaseFormItem :label="$t('portal.outcomesPanel.fieldDescription')" for-id="out-desc">
        <BaseTextarea id="out-desc" v-model="form.description" :rows="3" maxlength="2000" />
      </BaseFormItem>
      <p v-if="formError" class="outcomes__error">{{ formError }}</p>
      <div class="outcomes__form-actions">
        <BaseButton type="submit" size="sm" :loading="submitting">
          {{ $t("portal.outcomesPanel.submitConfirm") }}
        </BaseButton>
        <BaseButton variant="outline" size="sm" :disabled="submitting" @click="closeForm">
          {{ $t("portal.outcomesPanel.cancel") }}
        </BaseButton>
      </div>
    </form>

    <BaseEmpty v-if="!outcomes.length" :text="$t('portal.outcomesPanel.empty')" icon="image" />
    <ul v-else class="outcomes__list">
      <li v-for="o in outcomes" :key="o.id" class="outcomes__item">
        <div class="outcomes__id">
          <span class="outcomes__title">{{ o.title }}</span>
          <span class="outcomes__type">{{ typeLabel(o.type) }}</span>
        </div>
        <StatusTag :status="o.status" />
        <BaseButton
          v-if="canManage && o.canResubmit"
          variant="outline"
          size="sm"
          @click="startResubmit(o)"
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
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import StatusTag from "../shell/StatusTag.vue";

const TYPE_KEYS = {
  image: "portal.outcomesPanel.typeImage",
  video: "portal.outcomesPanel.typeVideo",
  article: "portal.outcomesPanel.typeArticle",
};

function emptyForm() {
  return { title: "", type: "", url: "", cover: "", description: "" };
}

export default {
  name: "OutcomesPanel",
  components: { BaseButton, BaseEmpty, BaseFormItem, BaseInput, BaseSelect, BaseTextarea, StatusTag },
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
    };
  },
  computed: {
    typeOptions() {
      return Object.keys(TYPE_KEYS).map((value) => ({ value, label: this.$t(TYPE_KEYS[value]) }));
    },
  },
  methods: {
    typeLabel(type) {
      const key = TYPE_KEYS[type];
      return key ? this.$t(key) : this.$t("portal.outcomesPanel.typeDefault");
    },
    toggleForm() {
      if (this.showForm && !this.editingOutcomeId) {
        this.closeForm();
        return;
      }
      this.showForm = true;
      this.editingOutcomeId = null;
      this.form = emptyForm();
      this.formError = "";
    },
    startResubmit(outcome) {
      this.showForm = true;
      this.editingOutcomeId = outcome.id;
      this.form = {
        title: outcome.title || "",
        type: outcome.type || "",
        url: outcome.url || "",
        cover: outcome.cover || "",
        description: outcome.description || "",
      };
      this.formError = "";
    },
    closeForm() {
      this.showForm = false;
      this.editingOutcomeId = null;
      this.form = emptyForm();
      this.formError = "";
    },
    onSubmit() {
      if (!this.form.title || !this.form.type || !this.form.url) {
        this.formError = this.$t("portal.outcomesPanel.requiredHint");
        return;
      }
      this.formError = "";
      this.submitting = true;
      const done = (error) => {
        this.submitting = false;
        if (error) {
          this.formError = error.message || String(error);
          return;
        }
        this.closeForm();
      };
      if (this.editingOutcomeId) {
        this.$emit("resubmit", this.editingOutcomeId, { ...this.form }, done);
      } else {
        this.$emit("submit", { ...this.form }, done);
      }
    },
  },
};
</script>

<style scoped>
.outcomes__toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 0.8rem;
}
.outcomes__form {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  padding: 1rem;
  margin-bottom: 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.outcomes__form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.8rem;
}
.outcomes__form-actions {
  display: flex;
  gap: 0.6rem;
}
.outcomes__error {
  font-size: 0.85rem;
  color: var(--danger);
}
.outcomes__list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.outcomes__item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.outcomes__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.outcomes__title {
  font-size: 0.98rem;
}
.outcomes__type {
  font-size: 0.76rem;
  opacity: 0.55;
}
@media (max-width: 48rem) {
  .outcomes__form-row {
    grid-template-columns: 1fr;
  }
}
</style>
