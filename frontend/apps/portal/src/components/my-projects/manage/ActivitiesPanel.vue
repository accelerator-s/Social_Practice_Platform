<template>
  <div class="acts">
    <div v-if="canManage" class="acts__toolbar">
      <BaseButton variant="outline" size="sm" @click="startCreate">
        {{ $t("portal.activitiesPanel.add") }}
      </BaseButton>
    </div>

    <form v-if="editing" class="acts__form" novalidate @submit.prevent="onSave">
      <BaseFormItem :label="$t('portal.activitiesPanel.fieldTitle')" required for-id="act-title">
        <BaseInput id="act-title" v-model="form.title" />
      </BaseFormItem>
      <div class="acts__form-row">
        <BaseFormItem :label="$t('portal.activitiesPanel.fieldDate')" required for-id="act-date">
          <BaseInput id="act-date" type="date" v-model="form.date" />
        </BaseFormItem>
        <BaseFormItem :label="$t('portal.activitiesPanel.fieldEndDate')" for-id="act-end">
          <BaseInput id="act-end" type="date" v-model="form.endDate" />
        </BaseFormItem>
      </div>
      <div class="acts__form-row">
        <BaseFormItem :label="$t('portal.activitiesPanel.fieldPlace')" required for-id="act-place">
          <BaseInput id="act-place" v-model="form.place" />
        </BaseFormItem>
        <BaseFormItem :label="$t('portal.activitiesPanel.fieldCapacity')" for-id="act-capacity">
          <BaseInput id="act-capacity" type="number" v-model="form.capacity" />
        </BaseFormItem>
      </div>
      <BaseFormItem :label="$t('portal.activitiesPanel.fieldDescription')" for-id="act-desc">
        <BaseTextarea id="act-desc" v-model="form.description" :rows="3" />
      </BaseFormItem>
      <div class="acts__form-actions">
        <BaseButton type="submit" size="sm" :loading="saving">
          {{ $t("portal.activitiesPanel.save") }}
        </BaseButton>
        <BaseButton variant="outline" size="sm" @click="cancelEdit">
          {{ $t("portal.activitiesPanel.cancel") }}
        </BaseButton>
      </div>
    </form>

    <p v-if="error" class="acts__error">{{ error }}</p>

    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />
    <BaseEmpty v-else-if="!activities.length" :text="$t('portal.activitiesPanel.empty')" icon="calendar" />
    <ul v-else class="acts__list">
      <li v-for="a in activities" :key="a.id" class="acts__item">
        <div class="acts__id">
          <span class="acts__title">{{ a.title }}</span>
          <span class="acts__meta">
            {{ a.date }}<template v-if="a.endDate"> ~ {{ a.endDate }}</template> · {{ a.place }}
          </span>
          <span class="acts__meta">
            {{ $t("portal.activitiesPanel.enrolled", { n: a.enrolled }) }} ·
            <template v-if="a.capacity > 0">{{ $t("portal.activitiesPanel.capacity", { n: a.capacity }) }}</template>
            <template v-else>{{ $t("portal.activitiesPanel.capacityUnlimited") }}</template>
          </span>
          <p v-if="a.description" class="acts__desc">{{ a.description }}</p>
        </div>
        <div v-if="canManage" class="acts__actions">
          <BaseButton variant="outline" size="sm" @click="startEdit(a)">
            {{ $t("portal.activitiesPanel.edit") }}
          </BaseButton>
          <BaseButton variant="outline" size="sm" @click="onDelete(a)">
            {{ $t("portal.activitiesPanel.remove") }}
          </BaseButton>
        </div>
      </li>
    </ul>
  </div>
</template>

<script>
// 面板自取数据：活动列表只有本面板消费，不必抬升到管理页统一加载。
import {
  fetchProjectActivities,
  createProjectActivity,
  updateProjectActivity,
  deleteProjectActivity,
} from "@shared/data/my-projects.js";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";

function emptyForm() {
  return { title: "", date: "", endDate: "", place: "", capacity: 0, description: "" };
}

export default {
  name: "ActivitiesPanel",
  components: { BaseButton, BaseEmpty, BaseLoading, BaseFormItem, BaseInput, BaseTextarea },
  props: {
    projectId: { type: String, required: true },
    canManage: { type: Boolean, default: false },
  },
  data() {
    return {
      activities: [],
      loading: true,
      editing: false,
      editingId: null,
      form: emptyForm(),
      saving: false,
      error: "",
    };
  },
  watch: {
    projectId: "load",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.error = "";
      try {
        this.activities = await fetchProjectActivities(this.projectId);
      } catch (e) {
        this.error = e.message;
      } finally {
        this.loading = false;
      }
    },
    startCreate() {
      this.editing = true;
      this.editingId = null;
      this.form = emptyForm();
      this.error = "";
    },
    startEdit(a) {
      this.editing = true;
      this.editingId = a.id;
      this.form = {
        title: a.title,
        date: a.date,
        endDate: a.endDate || "",
        place: a.place,
        capacity: a.capacity,
        description: a.description || "",
      };
      this.error = "";
    },
    cancelEdit() {
      this.editing = false;
      this.editingId = null;
      this.error = "";
    },
    async onSave() {
      if (!this.form.title || !this.form.date || !this.form.place) {
        this.error = this.$t("portal.activitiesPanel.requiredHint");
        return;
      }
      this.saving = true;
      this.error = "";
      const payload = {
        title: this.form.title,
        date: this.form.date,
        endDate: this.form.endDate || null,
        place: this.form.place,
        capacity: Number(this.form.capacity) || 0,
        description: this.form.description,
      };
      try {
        if (this.editingId) {
          await updateProjectActivity(this.projectId, this.editingId, payload);
        } else {
          await createProjectActivity(this.projectId, payload);
        }
        this.editing = false;
        this.editingId = null;
        await this.load();
      } catch (e) {
        this.error = e.message;
      } finally {
        this.saving = false;
      }
    },
    async onDelete(a) {
      this.error = "";
      try {
        await deleteProjectActivity(this.projectId, a.id);
        await this.load();
      } catch (e) {
        this.error = e.message;
      }
    },
  },
};
</script>

<style scoped>
.acts__toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 0.8rem;
}
.acts__form {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  padding: 1rem;
  margin-bottom: 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.acts__form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.8rem;
}
.acts__form-actions {
  display: flex;
  gap: 0.6rem;
}
.acts__error {
  font-size: 0.85rem;
  color: var(--danger);
  margin-bottom: 0.8rem;
}
.acts__list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.acts__item {
  display: flex;
  align-items: flex-start;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.acts__id {
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
  margin-right: auto;
}
.acts__title {
  font-size: 0.98rem;
}
.acts__meta {
  font-size: 0.76rem;
  opacity: 0.55;
}
.acts__desc {
  font-size: 0.86rem;
  opacity: 0.8;
  margin-top: 0.35rem;
}
.acts__actions {
  display: flex;
  gap: 0.5rem;
}
@media (max-width: 48rem) {
  .acts__form-row {
    grid-template-columns: 1fr;
  }
}
</style>
