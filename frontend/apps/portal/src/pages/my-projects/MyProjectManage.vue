<template>
  <div class="manage">
    <main class="manage__main">
      <BaseBackLink class="manage__back" :to="$loc({ name: $routes.workspace.projects.list })">
        {{ $t("portal.myProjectManage.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading && !project" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!project && loadError" :text="loadError" icon="alert" />

      <BaseEmpty v-else-if="!project" :text="$t('portal.myProjectManage.notFound')" icon="alert" />

      <template v-else>
        <div class="manage__head">
          <HeadingSeparator :caption="locationLine" />
          <div class="manage__title-row">
            <h1 class="manage__title">{{ project.name }}</h1>
            <StatusTag :status="project.memberRole" />
            <StatusTag :status="project.reviewStatus" />
            <StatusTag v-if="isApproved" :status="project.status" />
          </div>
          <p class="manage__summary">{{ project.summary }}</p>
          <div v-if="isApproved && !canManage" class="manage__top-actions">
            <span class="manage__readonly">{{ $t("portal.myProjectManage.readonly") }}</span>
          </div>
        </div>

        <!-- 审核通过前只有申报流程，运营标签整体隐藏。 -->
        <template v-if="!isApproved">
          <DeclarationStatusCard
            class="manage__declare-card"
            :review-status="project.reviewStatus"
            :review-note="project.reviewNote || ''"
            :can-manage="canManage"
            @edit="goEditDeclaration"
          />
        </template>

        <nav v-if="isApproved" class="manage__tabs" role="tablist">
          <button
            v-for="t in tabs"
            :key="t.value"
            type="button"
            class="manage__tab"
            :class="{ 'is-active': t.value === tab }"
            @click="tab = t.value"
          >
            {{ t.label }}
          </button>
        </nav>

        <fieldset v-if="isApproved" class="manage__panel" :disabled="memberActionBusy">
          <SchedulePanel
            v-show="tab === 'schedule'"
            :schedule="project.schedule"
            :can-manage="canManage"
            :saving-index="scheduleSavingIndex"
            @set-completion="onSetScheduleCompletion"
          />
          <ActivitiesPanel
            ref="activitiesPanel"
            v-show="tab === 'activities'"
            :project-id="project.id"
            :schedule="project.schedule"
            :applications="project.applications"
            :can-manage="canManage"
            :listing-status="project.listingStatus"
            :locations="project.locations"
            @decide="onDecide"
          />
          <MembersPanel
            v-show="tab === 'members'"
            :members="project.members"
            :applications="membershipApplications"
            :invitations="memberInvitations"
            :can-manage="canManage"
            :membership-enabled="project.reviewStatus === 'approved'"
            :recruitment-enabled="project.memberRecruitmentEnabled"
            :listing-status="project.listingStatus"
            :recruitment-saving="recruitmentSaving"
            :member-limit="project.memberLimit"
            :member-limit-saving="memberLimitSaving"
            :member-role="project.memberRole"
            @set-recruitment="onSetRecruitment"
            @set-member-limit="onSetMemberLimit"
            @invite="onInvite"
            @withdraw-invitation="onWithdrawInvitation"
            @decide-application="onMembershipDecision"
            @decide-leave="onLeaveDecision"
            @request-leave="onRequestLeave"
            @remove="onRemove"
          />
          <OutcomesPanel
            ref="outcomesPanel"
            :active="tab === 'outcomes'"
            :members="project.members"
            v-show="tab === 'outcomes'"
            :outcomes="project.outcomes"
            :project-id="project.id"
            :can-manage-categories="canManage"
            :can-manage="canEditOutcomes"
            @updated="onOutcomeUpdated"
            @category-deleted="onOutcomeCategoryDeleted"
            @resubmit="onResubmit"
            @submit="onSubmitOutcome"
          />
        </fieldset>
      </template>
    </main>
  </div>
</template>

<script>
import {
  fetchMyProject,
  setScheduleCompletion,
  decideApplication,
  submitOutcome,
  submitOutcomeBatch,
  resubmitOutcome,
  setProjectRecruitment,
  setProjectMemberLimit,
  inviteProjectMember,
  fetchMembershipApplications,
  fetchMemberInvitations,
  withdrawMemberInvitation,
  decideMembershipApplication,
  requestProjectLeave,
  decideProjectLeave,
  removeProjectMember,
} from "@shared/data/my-projects.js";
import { locationLineLabel } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import StatusTag from "../../components/my-projects/shell/StatusTag.vue";
import DeclarationStatusCard from "../../components/my-projects/declare/DeclarationStatusCard.vue";
import SchedulePanel from "../../components/my-projects/manage/SchedulePanel.vue";
import ActivitiesPanel from "../../components/my-projects/manage/ActivitiesPanel.vue";
import MembersPanel from "../../components/my-projects/manage/MembersPanel.vue";
import OutcomesPanel from "../../components/my-projects/manage/OutcomesPanel.vue";

const TABS = [
  { labelKey: "portal.myProjectManage.tabSchedule", value: "schedule" },
  { labelKey: "portal.myProjectManage.tabActivities", value: "activities" },
  { labelKey: "portal.myProjectManage.tabMembers", value: "members" },
  { labelKey: "portal.myProjectManage.tabOutcomes", value: "outcomes" },
];

export default {
  name: "MyProjectManage",
  components: {
    HeadingSeparator,
    BaseBackLink,
    BaseEmpty,
    BaseLoading,
    StatusTag,
    DeclarationStatusCard,
    SchedulePanel,
    ActivitiesPanel,
    MembersPanel,
    OutcomesPanel,
  },
  data() {
    return {
      project: null,
      membershipApplications: [],
      memberInvitations: [],
      loading: true,
      tab: "schedule",
      actionError: "",
      memberActionBusy: false,
      scheduleSavingIndex: null,
      recruitmentSaving: false,
      memberLimitSaving: false,
      declareError: "",
      loadError: "",
    };
  },
  computed: {
    locationLine() {
      return locationLineLabel(this.project.locations, (key, params) => this.$t(key, params));
    },
    tabs() {
      return TABS.map((t) => ({ value: t.value, label: this.$t(t.labelKey) }));
    },
    isApproved() {
      return !!this.project && this.project.reviewStatus === "approved";
    },
    canManage() {
      return !!this.project && this.project.memberRole === "owner";
    },
    canEditOutcomes() {
      return !!this.project && ["owner", "member"].includes(this.project.memberRole);
    },
  },
  watch: {
    "$route.params.projectId": "load",
    tab() {
      this.actionError = "";
    },
  },
  async beforeRouteLeave(to, from, next) {
    next(await this.canLeaveOutcomes());
  },
  async beforeRouteUpdate(to, from, next) {
    next(to.params.projectId === from.params.projectId || await this.canLeaveOutcomes());
  },
  created() {
    this.load();
  },
  methods: {
    canLeaveOutcomes() {
      return !this.$refs.outcomesPanel || this.$refs.outcomesPanel.canDiscard();
    },
    async load() {
      const id = this.$route.params.projectId;
      if (this.project && String(this.project.id) !== String(id)) this.project = null;
      this.loading = true;
      this.loadError = "";
      this.actionError = "";
      this.declareError = "";
      try {
        const project = await fetchMyProject(id);
        const managing = project && project.memberRole === "owner" && project.reviewStatus === "approved";
        const [applications, invitations] = managing
          ? await Promise.all([fetchMembershipApplications(project.id), fetchMemberInvitations(project.id)])
          : [[], []];
        if (id !== this.$route.params.projectId) return;
        this.project = project;
        this.membershipApplications = applications;
        this.memberInvitations = invitations;
      } catch (e) {
        if (id !== this.$route.params.projectId) return;
        this.loadError = this.$notify(e.message || this.$t("portal.myProjectManage.loadFailed"));
      } finally {
        if (id === this.$route.params.projectId) this.loading = false;
      }
    },
    async goEditDeclaration() {
      this.declareError = "";
      try {
        await this.$router.push(
          this.$loc({
            name: this.$routes.workspace.projects.edit,
            params: { projectId: this.project.id },
          })
        );
      } catch (e) {
        if (e && e.name === "NavigationDuplicated") return;
        this.declareError = this.$notify(this.$t("portal.myProjectManage.editFailed"));
      }
    },
    async onSetScheduleCompletion({ index, done }) {
      if (this.scheduleSavingIndex !== null) return;
      const projectId = this.project.id;
      this.scheduleSavingIndex = index;
      this.actionError = "";
      try {
        const updated = await setScheduleCompletion(projectId, index, done);
        if (this.project && this.project.id === projectId) this.project.schedule = updated.schedule;
      } catch (e) {
        if (this.project && this.project.id === projectId) {
          this.actionError = this.$notify(e.message || this.$t("portal.myProjectManage.actionFailed"));
        }
      } finally {
        this.scheduleSavingIndex = null;
      }
    },
    async onDecide({ id, status }) {
      if (this.memberActionBusy) return;
      this.memberActionBusy = true;
      this.actionError = "";
      try {
        await decideApplication(this.project.id, id, status);
        const a = this.project.applications.find((x) => x.id === id);
        if (a) a.status = status;
        if (this.$refs.activitiesPanel) await this.$refs.activitiesPanel.load();
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("portal.myProjectManage.actionFailed"));
        return false;
      } finally { this.memberActionBusy = false; }
    },
    async onSetRecruitment(enabled) {
      if (this.recruitmentSaving) return;
      this.recruitmentSaving = true;
      try {
        await setProjectRecruitment(this.project.id, enabled);
        this.project.memberRecruitmentEnabled = enabled;
      } catch (e) {
        this.$notify(e.message || this.$t("portal.myProjectManage.actionFailed"));
      } finally {
        this.recruitmentSaving = false;
      }
    },
    async onSetMemberLimit(memberLimit) {
      if (this.memberLimitSaving) return;
      this.memberLimitSaving = true;
      try {
        await setProjectMemberLimit(this.project.id, memberLimit);
        await this.load();
      } catch (e) {
        this.$notify(e.message || this.$t("portal.myProjectManage.actionFailed"));
      } finally {
        this.memberLimitSaving = false;
      }
    },
    async onInvite(email, done) {
      const success = await this.runMemberAction(async () => {
        await inviteProjectMember(this.project.id, email);
        this.memberInvitations = await fetchMemberInvitations(this.project.id);
      });
      if (done) done(success);
    },
    async onWithdrawInvitation(id) {
      if (!await this.$confirm(this.$t("portal.membersPanel.withdrawInvitationConfirm"))) return;
      await this.runMemberAction(async () => {
        await withdrawMemberInvitation(this.project.id, id);
        this.memberInvitations = this.memberInvitations.filter((item) => item.id !== id);
      });
    },
    async onMembershipDecision({ id, status }) {
      await this.runMemberAction(async () => {
        await decideMembershipApplication(this.project.id, id, status);
        await this.load();
      });
    },
    async onLeaveDecision({ id, status }) {
      await this.runMemberAction(async () => {
        await decideProjectLeave(this.project.id, id, status);
        await this.load();
      });
    },
    async onRequestLeave() {
      await this.runMemberAction(async () => {
        await requestProjectLeave(this.project.id);
        await this.load();
      });
    },
    async onRemove(id) {
      if (!await this.$confirm(this.$t("portal.membersPanel.removeConfirm"))) return;
      await this.runMemberAction(async () => {
        await removeProjectMember(this.project.id, id);
        await this.load();
      });
    },
    async runMemberAction(action) {
      if (this.memberActionBusy) return false;
      this.memberActionBusy = true;
      this.actionError = "";
      try {
        await action();
        return true;
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("portal.myProjectManage.actionFailed"));
        return false;
      } finally { this.memberActionBusy = false; }
    },
    onOutcomeUpdated(updated) {
      const index = this.project.outcomes.findIndex(item => item.id === updated.id);
      if (index >= 0) this.$set(this.project.outcomes, index, updated);
    },
    onOutcomeCategoryDeleted(id) {
      this.project.outcomes.forEach(item => { if (item.category && item.category.id === id) this.$set(item, 'category', null); });
    },
    async onResubmit(id, payload, done, onProgress) {
      this.actionError = "";
      try {
        const updated = await resubmitOutcome(this.project.id, id, payload, onProgress);
        const outcome = this.project.outcomes.find((item) => item.id === id);
        if (outcome) {
          this.project.outcomes.splice(this.project.outcomes.indexOf(outcome), 1);
          this.project.outcomes.unshift(updated);
        }
        done();
      } catch (e) {
        done(e);
      }
    },
    async onSubmitOutcome(payload, done, onProgress) {
      this.actionError = "";
      try {
        if (payload.resourceFiles && payload.resourceFiles.length > 1) {
          const created = await submitOutcomeBatch(this.project.id, payload, onProgress);
          this.project.outcomes.unshift(...created);
        } else {
          const created = await submitOutcome(this.project.id, payload, onProgress);
          this.project.outcomes.unshift(created);
        }
        done();
      } catch (e) {
        done(e);
      }
    },
  },
};
</script>

<style scoped>
.manage {
  position: relative;
  min-height: 100%;
}
.manage__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 4rem;
}

.manage >>> button.base-btn:not(.base-btn--icon),
.manage >>> .file-picker__button {
  min-height: 2.25rem;
  padding: 0.42rem 1rem;
  border-radius: 6px;
  font-size: 0.875rem;
  line-height: 1.4;
}
.manage >>> button.base-btn:not(.base-btn--icon) { min-width: 4.2rem; }
/* 进度安排的完成/撤销、活动/成果卡片里的行内次要操作，允许比页内表单控件矮一档。
   必须带上 .manage 前缀：否则会被上面这条归一化规则按优先级盖掉。 */
.manage >>> .schedule__actions button.base-btn:not(.base-btn--icon),
.manage >>> .acts__actions button.base-btn:not(.base-btn--icon),
.manage >>> .outcomes__item-actions button.base-btn:not(.base-btn--icon),
.manage >>> .outcomes__move button.base-btn:not(.base-btn--icon),
.manage >>> .cat-manager__actions button.base-btn:not(.base-btn--icon) {
  min-height: 2rem;
  padding: 0.3rem 1rem;
}
.manage >>> .acts__add,
.manage >>> .selection-groups__add,
.manage >>> .outcomes__add,
.manage >>> .cat-manager__add:not(.is-empty) {
  min-height: 2.7rem;
  padding: 0.42rem 1rem;
  border-radius: 6px;
  font-size: 0.875rem;
  line-height: 1.4;
}

/* 统一管理页表单控件尺寸（文本框、选择器、日期时间选择器）与按钮等高 (36px / 2.25rem)，字体统一 14px (0.875rem) */
.manage >>> .base-input,
.manage >>> .base-select__trigger,
.manage >>> .drp__field,
.manage >>> .time-picker__trigger {
  min-height: 2.25rem;
  padding: 0.42rem 0.75rem;
  font-size: 0.875rem;
  border-radius: 6px;
}

.manage__title-row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.manage__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.manage__summary {
  margin-top: 0.6rem;
  font-size: 0.875rem;
  line-height: 1.6;
  color: var(--ink-secondary);
}
.manage__top-actions {
  margin-top: 1rem;
}
.manage__readonly {
  font-size: 0.8rem;
  color: var(--ink-secondary);
}
.manage__declare-card {
  margin-top: 1.8rem;
}
.manage__declare-error {
  margin-top: 1.4rem;
  margin-bottom: 0;
}
.manage__tabs {
  display: flex;
  flex-wrap: nowrap;
  gap: 0.4rem;
  margin-top: 1.8rem;
  border-bottom: 1px solid var(--border);
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: thin;
}
.manage__tab {
  min-height: 2.75rem;
  font-family: inherit;
  font-size: 0.9rem;
  padding: 0.6rem 1rem;
  border: none;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 70%, transparent);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: color 0.2s, border-color 0.2s, background-color 0.16s ease;
  flex: 0 0 auto;
  white-space: nowrap;
}
.manage__tab:hover {
  color: var(--pencil);
}
.manage__tab:active {
  background: var(--accent-soft);
}
.manage__tab:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: -3px;
}
.manage__tab.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.manage__panel {
  border: 0;
  min-width: 0;
  margin-top: 1.6rem;
}
.manage__error {
  font-size: 0.85rem;
  color: var(--danger);
  margin-bottom: 0.8rem;
}
@media (max-width: 36rem) {
  .manage >>> button.base-btn:not(.base-btn--icon),
  .manage >>> .file-picker__button { min-height: 2.35rem; padding-inline: 0.9rem; }
  .manage >>> .base-input,
  .manage >>> .base-select__trigger,
  .manage >>> .drp__field,
  .manage >>> .time-picker__trigger { min-height: 2.35rem; }
  .manage >>> .acts__form-actions,
  .manage >>> .selection-groups__actions { display: flex; flex-wrap: wrap; gap: 0.75rem; }
  .manage >>> .acts__form-actions > .base-btn,
  .manage >>> .selection-groups__actions > .base-btn { flex: 1 1 6rem; }
  /* 窄屏回到单列：按钮、报名块各占一行（DOM 顺序即上下顺序）。 */
  .manage >>> .acts__item { grid-template-columns: minmax(0, 1fr); }
  .manage >>> .acts__id,
  .manage >>> .acts__actions,
  .manage >>> .acts__registrations { grid-area: auto; }
  .manage >>> .acts__actions { justify-self: end; margin-top: 0.8rem; flex-wrap: wrap; }
  .manage >>> .selection-groups__saved li { flex-wrap: wrap; }
  .manage >>> .selection-groups__saved li > div { flex: 1 1 12rem; }
  .manage__main {
    padding: var(--page-content-top) 1.1rem 3rem;
  }

  .manage__tabs {
    margin-right: -1.1rem;
    padding-right: 1.1rem;
  }
  .manage__tab {
    padding-inline: 0.8rem;
  }
  .manage__panel {
  border: 0;
  min-width: 0;
    margin-top: 1.3rem;
  }
}
</style>
