<template>
  <div class="acts">
    <template v-if="!groupEditing">
    <h3 class="acts__list-title">{{ $t("portal.activitiesPanel.listTitle") }}</h3>
    <form v-if="editing" class="acts__form" novalidate @submit.prevent="onSave">
      <div class="acts__form-row">
      <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldTitle')" required for-id="act-title">
        <BaseInput id="act-title" v-model="form.title" />
      </BaseFormItem>
      <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldDates')" required for-id="act-dates">
        <BaseDateRangePicker
          input-id="act-dates"
          :allowed-ranges="schedule"
          :start="form.date"
          :end="form.endDate"
          @change="form.date = $event.start; form.endDate = $event.end"
        />
      </BaseFormItem>
      </div>
      <div class="acts__form-row">
        <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldPlace')" required for-id="act-place">
          <BaseInput id="act-place" v-model="form.place" />
        </BaseFormItem>
        <BaseFormItem stacked :label="$t('portal.activitiesPanel.fieldCapacity')" for-id="act-capacity">
          <BaseInput id="act-capacity" type="number" v-model="form.capacity" :disabled="form.policy.mode === 'required'" />
        </BaseFormItem>
      </div>
      <div class="acts__form-row">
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
      </div>
      <ActivityPolicyEditor :value="form.policy" :disabled="policyLocked" @input="updatePolicy" />
      <div class="acts__form-actions">
        <BaseButton type="submit" size="sm" :loading="saving">
          {{ $t("portal.activitiesPanel.save") }}
        </BaseButton>
        <BaseButton variant="outline" size="sm" @click="cancelEdit">
          {{ $t("portal.activitiesPanel.cancel") }}
        </BaseButton>
      </div>
    </form>


    <template v-if="!activeSettings">
    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />
    <BaseEmpty v-else-if="!activities.length" :text="$t('portal.activitiesPanel.empty')" icon="calendar" />
    <ul v-else class="acts__list">
      <li v-for="a in activities" :key="a.id" class="acts__item">
        <div class="acts__id">
          <span class="acts__title" :title="a.title">{{ a.title }}</span>
          <span class="acts__meta">
            {{ a.date }}<template v-if="a.endDate && a.endDate !== a.date"> ~ {{ a.endDate }}</template> · {{ a.place }}
            <template v-if="locationNames(a)">
              · {{ $t("portal.activitiesPanel.locationsLabel") }}：{{ locationNames(a) }}
            </template>
            · {{ $t("portal.activitiesPanel.enrolled", { n: a.enrolled }) }} ·
            <template v-if="a.capacity > 0">{{ $t("portal.activitiesPanel.capacity", { n: a.capacity }) }}</template>
            <template v-else>{{ $t("portal.activitiesPanel.capacityUnlimited") }}</template>
          </span>
          <p v-if="a.description" class="acts__desc">{{ a.description }}</p>
        </div>
        <div class="acts__actions">
          <BaseButton v-if="canManage" variant="outline" size="sm" @click="startEdit(a)">
            {{ $t("portal.activitiesPanel.edit") }}
          </BaseButton>
          <BaseButton
            v-if="canManage"
            variant="outline"
            size="sm"
            tone="danger"
            @click="onDelete(a)"
          >
            {{ $t("portal.activitiesPanel.remove") }}
          </BaseButton>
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
    </template>
    <button v-if="canManage && !editing && !loading" type="button" class="acts__add" @click="startCreate">
      <BaseIcon name="plus" :size="16" />
      {{ $t("portal.activitiesPanel.add") }}
    </button>
    </template>
    <ActivitySelectionGroups v-if="canManage && activities.length" v-show="!editing" :open.sync="groupEditing" :project-id="projectId" :activities="activities" :applications="applications" @saved="load" />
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
import ActivityPolicyEditor from "./ActivityPolicyEditor.vue";
import ActivitySelectionGroups from "./ActivitySelectionGroups.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseFormItem from "@shared/components/ui/form/BaseFormItem.vue";
import BaseDateRangePicker from "@shared/components/ui/form/BaseDateRangePicker.vue";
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
    policy: { mode: "optional", group: "", choices: 0, countMode: "", reviewRequired: true, registrationDeadline: "", cancelDeadline: "", startTime: "09:00", deadlineReminder: true, startReminder: true, preventConflict: false },
  };
}

export default {
  name: "ActivitiesPanel",
  components: {
    BaseIcon,
    BaseButton,
    ActivityPolicyEditor,
    ActivitySelectionGroups,
    BaseEmpty,
    BaseLoading,
    BaseFormItem,
    BaseInput,
    BaseDateRangePicker,
    BaseTextarea,
    StatusTag,
    LocationSeqPicker,
  },
  props: {
    projectId: { type: String, required: true },
    schedule: { type: Array, default: () => [] },
    applications: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
    listingStatus: { type: String, default: "offline" },
    locations: { type: Array, default: () => [] },
  },
  data() {
    return {
      activities: [],
      loading: true,
      activeSettings: null,
      editingId: null,
      form: emptyForm(),
      saving: false,
      expandedActivityId: null,
      error: "",
    };
  },
  computed: {
    editing: {
      get() { return this.activeSettings === 'activity'; },
      set(open) {
        if (open) this.activeSettings = 'activity';
        else if (this.editing) this.activeSettings = null;
      },
    },
    groupEditing: {
      get() { return this.activeSettings === 'group'; },
      set(open) {
        if (open) this.activeSettings = 'group';
        else if (this.groupEditing) this.activeSettings = null;
      },
    },
    policyLocked() { return !!this.editingId && (this.form.policy.mode === 'choice' || this.hasActiveRegistrations(this.editingId)); },
  },
  watch: {
    projectId: "load",
  },
  created() {
    this.load();
  },
  methods: {
    updatePolicy(policy) { this.form.policy = policy; if (policy.mode === 'required') this.form.capacity = 0; },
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
        this.error = this.$notify(e.message);
      } finally {
        this.loading = false;
      }
    },
    startCreate() {
      this.editing = true;
      this.editingId = null;
      this.form = emptyForm();
      this.error = "";
      this.$nextTick(() => {
        const input = this.$el.querySelector("#act-title");
        if (input) input.focus();
      });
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
        policy: { ...emptyForm().policy, ...(a.policy || {}) },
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
        this.error = this.$notify(this.$t("portal.activitiesPanel.requiredHint"));
        return;
      }
      const end = this.form.endDate || this.form.date;
      if (end < this.form.date || !this.schedule.some((phase) =>
        phase.date && phase.date <= this.form.date && end <= (phase.endDate || phase.date)
      )) {
        this.error = this.$notify(this.$t("portal.activitiesPanel.dateWithinSchedule"));
        return;
      }
      if (!this.form.locationSeqs.length) {
        this.error = this.$notify(this.$t("portal.activitiesPanel.locationsRequired"));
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
        policy: this.policyLocked ? undefined : this.form.policy,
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
        this.error = this.$notify(e.message);
      } finally {
        this.saving = false;
      }
    },
    async onDelete(a) {
      this.error = "";
      if (this.hasActiveRegistrations(a.id)) {
        this.$notify(this.$t("portal.activitiesPanel.deleteProtected"));
        return;
      }
      try {
        await deleteProjectActivity(this.projectId, a.id);
        await this.load();
      } catch (e) {
        if (e.body && e.body.error === "ACTIVITY_HAS_ACTIVE_REGISTRATIONS") {
          this.$notify(this.$t("portal.activitiesPanel.deleteProtected"));
          return;
        }
        this.error = this.$notify(e.message);
      }
    },
  },
};
</script>

<style scoped>
.acts__list-title { margin: 0 0 0.875rem; font-size: 1.05rem; line-height: 1.5; font-weight: 600; color: var(--ink); }
.acts__add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  width: 100%;
  min-height: 2.25rem;
  margin-top: 0.7rem;
  padding: 0.42rem 1rem;
  border: 1px dashed var(--border);
  border-radius: 6px;
  background: transparent;
  color: var(--ink-secondary);
  font: inherit;
  font-size: 0.875rem;
  cursor: pointer;
  transition: background 0.2s, border-color 0.2s, color 0.2s;
}
.acts__add:hover {
  color: var(--pencil);
  border-color: var(--pencil);
  background: var(--accent-soft);
}
.acts__add:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 3px;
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
  grid-template-columns: repeat(auto-fit,minmax(min(100%,18rem),1fr));
  gap: 1.25rem;
}
.acts__form-row > * { min-width:0; }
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
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
/* 编辑/删除要卡在整个卡片高度上居中，所以卡片排成 grid：按钮跨两行，
   报名块单独占第二行且通栏，分隔线不会被右侧按钮截断。 */
.acts__item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  column-gap: 0.8rem;
  padding: 0.8rem 1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.acts__id {
  grid-area: 1 / 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}
.acts__title {
  font-size: 0.95rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.acts__meta {
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--ink-secondary);
  white-space: nowrap;
  overflow-x: auto;
}
.acts__desc {
  font-size: 0.875rem;
  line-height: 1.6;
  color: var(--ink-secondary);
  margin-top: 0.35rem;
}
.acts__actions {
  grid-area: 1 / 2 / 3 / 3;
  display: flex;
  gap: 0.5rem;
}
.acts__registrations {
  grid-area: 2 / 1 / 3 / 3;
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
  font-size: 0.85rem;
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
.acts__registration-head strong {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--ink);
}
.acts__registration-info span,
.acts__registration-info p {
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--ink-secondary);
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
