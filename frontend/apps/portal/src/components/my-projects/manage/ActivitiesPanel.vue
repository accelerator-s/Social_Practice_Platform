<template>
  <div class="acts">
    <div v-if="canManage" class="acts__toolbar">
      <BaseButton variant="outline" size="sm" @click="startCreate">
        {{ $t("portal.activitiesPanel.add") }}
      </BaseButton>
    </div>

    <form v-if="editing" class="acts__form" novalidate @submit.prevent="onSave">
      <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldTitle')" required for-id="act-title">
        <BaseInput id="act-title" v-model="form.title" />
      </BaseFormItem>
      <div class="acts__form-row">
        <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldDate')" required for-id="act-date">
          <BaseInput id="act-date" type="date" v-model="form.date" />
        </BaseFormItem>
        <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldEndDate')" for-id="act-end">
          <BaseInput id="act-end" type="date" v-model="form.endDate" />
        </BaseFormItem>
      </div>
      <div class="acts__form-row">
        <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldPlace')" required for-id="act-place">
          <BaseInput id="act-place" v-model="form.place" />
        </BaseFormItem>
        <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldCapacity')" for-id="act-capacity">
          <BaseInput id="act-capacity" type="number" v-model="form.capacity" />
        </BaseFormItem>
      </div>
      <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldLocations')" required>
        <LocationSeqPicker
          :locations="locations"
          :value="form.locationSeqs"
          @input="form.locationSeqs = $event"
        />
      </BaseFormItem>
      <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldDescription')" for-id="act-desc">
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
        <div class="acts__summary">
          <div class="acts__id">
            <span class="acts__title">{{ a.title }}</span>
            <span class="acts__meta">
              {{ a.date }}<template v-if="a.endDate"> ~ {{ a.endDate }}</template> · {{ a.place }}
            </span>
            <span v-if="locationNames(a)" class="acts__meta">
              {{ $t("portal.activitiesPanel.locationsLabel") }}：{{ locationNames(a) }}
            </span>
            <span class="acts__meta">
              {{ $t("portal.activitiesPanel.enrolled", { n: a.enrolled }) }} ·
              <template v-if="a.capacity > 0">{{ $t("portal.activitiesPanel.capacity", { n: a.capacity }) }}</template>
              <template v-else>{{ $t("portal.activitiesPanel.capacityUnlimited") }}</template>
            </span>
            <p v-if="a.description" class="acts__desc">{{ a.description }}</p>
          </div>
          <div class="acts__actions">
            <BaseButton
              variant="outline"
              size="sm"
              :disabled="!canOpenRegistration(a)"
              :title="registrationUnavailableReason(a)"
              @click="openRegistration(a)"
            >
              {{ registrationActionLabel(a) }}
            </BaseButton>
            <BaseButton v-if="canManage" variant="outline" size="sm" @click="startEdit(a)">
              {{ $t("portal.activitiesPanel.edit") }}
            </BaseButton>
            <BaseButton
              v-if="canManage"
              variant="outline"
              size="sm"
              @click="onDelete(a)"
            >
              {{ $t("portal.activitiesPanel.remove") }}
            </BaseButton>
          </div>
        </div>

        <div v-if="applicationsFor(a.id).length" class="acts__registrations">
          <button type="button" class="acts__registrations-toggle" @click="toggleApplications(a.id)">
            <span>
              {{
                $t("portal.activitiesPanel.registrations", {
                  total: applicationsFor(a.id).length,
                  pending: pendingApplicationsFor(a.id).length,
                })
              }}
            </span>
            <span aria-hidden="true">{{ expandedActivityId === a.id ? "-" : "+" }}</span>
          </button>

          <ul v-if="expandedActivityId === a.id" class="acts__registration-list">
            <li v-for="application in applicationsFor(a.id)" :key="application.id">
              <div class="acts__registration-info">
                <div class="acts__registration-head">
                  <strong>{{ application.name }}</strong>
                  <StatusTag :status="application.status" />
                </div>
                <span>{{ application.studentId }} · {{ application.contact }}</span>
                <span v-if="application.requestedAt">{{ formatRequestedAt(application.requestedAt) }}</span>
                <p v-if="application.note">{{ application.note }}</p>
              </div>
              <div v-if="canManage && application.status === 'pending'" class="acts__registration-actions">
                <BaseButton
                  size="sm"
                  @click="$emit('decide', { id: application.id, status: 'approved' })"
                >
                  {{ $t("portal.activitiesPanel.approveRegistration") }}
                </BaseButton>
                <BaseButton
                  variant="outline"
                  size="sm"
                  @click="$emit('decide', { id: application.id, status: 'rejected' })"
                >
                  {{ $t("portal.activitiesPanel.rejectRegistration") }}
                </BaseButton>
              </div>
            </li>
          </ul>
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
import StatusTag from "../shell/StatusTag.vue";
import LocationSeqPicker from "./LocationSeqPicker.vue";

function emptyForm() {
  return {
    title: "",
    date: "",
    endDate: "",
    place: "",
    capacity: 0,
    description: "",
    locationSeqs: [],
  };
}

export default {
  name: "ActivitiesPanel",
  components: {
    BaseButton,
    BaseEmpty,
    BaseLoading,
    BaseFormItem,
    BaseInput,
    BaseTextarea,
    StatusTag,
    LocationSeqPicker,
  },
  props: {
    projectId: { type: String, required: true },
    applications: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
    listingStatus: { type: String, default: "offline" },
    locations: { type: Array, default: () => [] },
  },
  data() {
    return {
      activities: [],
      loading: true,
      editing: false,
      editingId: null,
      form: emptyForm(),
      saving: false,
      expandedActivityId: null,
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
    locationNames(activity) {
      const seqs = Array.isArray(activity.locationSeqs) ? activity.locationSeqs : [];
      return seqs
        .map((seq) => {
          const loc = this.locations[seq];
          if (!loc) return "";
          const base = loc.city || loc.province || "";
          return [base, loc.address].filter(Boolean).join(" · ");
        })
        .filter(Boolean)
        .join("、");
    },
    applicationsFor(activityId) {
      return this.applications.filter(
        (application) => String(application.activityId) === String(activityId)
      );
    },
    pendingApplicationsFor(activityId) {
      return this.applicationsFor(activityId).filter(
        (application) => application.status === "pending"
      );
    },
    hasActiveRegistrations(activityId) {
      return this.applicationsFor(activityId).some(
        (application) => application.status === "pending" || application.status === "approved"
      );
    },
    hasActiveOwnRegistration(activity) {
      return !!activity && ["pending", "approved"].includes(activity.registrationStatus);
    },
    isActivityEnded(activity) {
      if (!activity) return false;
      const effectiveEnd = activity.endDate || activity.date;
      if (!effectiveEnd) return false;
      const now = new Date();
      const today = [
        now.getFullYear(),
        String(now.getMonth() + 1).padStart(2, "0"),
        String(now.getDate()).padStart(2, "0"),
      ].join("-");
      return effectiveEnd < today;
    },
    isActivityFull(activity) {
      return !!activity && activity.capacity > 0 && activity.enrolled >= activity.capacity;
    },
    canOpenRegistration(activity) {
      if (this.listingStatus !== "online" || this.isActivityEnded(activity)) return false;
      return this.hasActiveOwnRegistration(activity) || !this.isActivityFull(activity);
    },
    registrationActionLabel(activity) {
      return this.hasActiveOwnRegistration(activity)
        ? this.$t("portal.activitiesPanel.viewRegistration")
        : this.$t("portal.activitiesPanel.register");
    },
    registrationUnavailableReason(activity) {
      if (this.listingStatus !== "online") {
        return this.$t("portal.activitiesPanel.registrationOffline");
      }
      if (this.isActivityEnded(activity)) return this.$t("portal.projectActivities.ended");
      if (this.isActivityFull(activity) && !this.hasActiveOwnRegistration(activity)) {
        return this.$t("portal.projectActivities.full");
      }
      return "";
    },
    openRegistration(activity) {
      if (!this.canOpenRegistration(activity)) return;
      this.$router.push(this.$loc({
        name: this.$routes.portal.projects.apply,
        params: { projectId: this.projectId },
        query: { activityId: activity.id },
      }));
    },
    toggleApplications(activityId) {
      this.expandedActivityId = this.expandedActivityId === activityId ? null : activityId;
    },
    formatRequestedAt(value) {
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) return value;
      return new Intl.DateTimeFormat(this.$i18n.locale === "zh" ? "zh-CN" : "en", {
        dateStyle: "medium",
        timeStyle: "short",
      }).format(date);
    },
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
        locationSeqs: Array.isArray(a.locationSeqs) ? a.locationSeqs.slice() : [],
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
      if (!this.form.locationSeqs.length) {
        this.error = this.$t("portal.activitiesPanel.locationsRequired");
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
        locationSeqs: this.form.locationSeqs,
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
      if (this.hasActiveRegistrations(a.id)) {
        window.alert(this.$t("portal.activitiesPanel.deleteProtected"));
        return;
      }
      try {
        await deleteProjectActivity(this.projectId, a.id);
        await this.load();
      } catch (e) {
        if (e.body && e.body.error === "ACTIVITY_HAS_ACTIVE_REGISTRATIONS") {
          window.alert(this.$t("portal.activitiesPanel.deleteProtected"));
          return;
        }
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
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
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
  padding: 0.8rem 1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.acts__summary {
  display: flex;
  align-items: flex-start;
  gap: 0.8rem;
  flex-wrap: wrap;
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
.acts__registrations {
  width: 100%;
  margin-top: 0.8rem;
  padding-top: 0.75rem;
  border-top: 1px solid var(--border);
}
.acts__registrations-toggle {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--pencil);
  font: inherit;
  font-size: 0.84rem;
  cursor: pointer;
  transition: transform 0.16s ease;
}
.acts__registrations-toggle:hover {
  transform: translateX(2px);
}
.acts__registrations-toggle:active {
  transform: translateX(0);
}
.acts__registration-list {
  display: flex;
  flex-direction: column;
  gap: 0;
  margin-top: 0.8rem;
  list-style: none;
}
.acts__registration-list > li {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.8rem 0;
  border-top: 1px dashed var(--border);
}
.acts__registration-info {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.22rem;
}
.acts__registration-head {
  display: flex;
  align-items: center;
  gap: 0.55rem;
  flex-wrap: wrap;
}
.acts__registration-info span,
.acts__registration-info p {
  font-size: 0.78rem;
  line-height: 1.5;
  opacity: 0.68;
  overflow-wrap: anywhere;
}
.acts__registration-actions {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
@media (max-width: 48rem) {
  .acts__form-row {
    grid-template-columns: 1fr;
  }
  .acts__registration-list > li {
    flex-direction: column;
  }
}
</style>
