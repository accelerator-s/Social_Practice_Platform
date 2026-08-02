<template>
  <div class="manage">
    <main class="manage__main">
      <BaseBackLink class="manage__back" :to="$loc({ name: $routes.workspace.projects.list })">
        {{ $t("portal.myProjectManage.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!project && loadError" :text="loadError" icon="alert" />

      <BaseEmpty v-else-if="!project" :text="$t('portal.myProjectManage.notFound')" icon="alert" />

      <template v-else>
        <div class="manage__head">
          <HeadingSeparator :caption="project.province" />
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
          <p v-if="declareError" class="manage__error manage__declare-error">{{ declareError }}</p>
          <DeclarationStatusCard
            class="manage__declare-card"
            :review-status="project.reviewStatus"
            :review-note="project.reviewNote || ''"
            :can-manage="canManage"
            @edit="goEditDeclaration"
            @submit="onSubmitForReview"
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

        <section v-if="isApproved" class="manage__panel">
          <p v-if="actionError" class="manage__error">{{ actionError }}</p>
          <SchedulePanel v-if="tab === 'schedule'" :schedule="project.schedule" />
          <ActivitiesPanel
            v-else-if="tab === 'activities'"
            :project-id="project.id"
            :applications="project.applications"
            :can-manage="canManage"
            :listing-status="project.listingStatus"
            @decide="onDecide"
          />
          <MembersPanel
            v-else-if="tab === 'members'"
            :members="project.members"
            :applications="membershipApplications"
            :can-manage="canManage"
            :membership-enabled="project.reviewStatus === 'approved'"
            :recruitment-enabled="project.memberRecruitmentEnabled"
            :listing-status="project.listingStatus"
            :recruitment-saving="recruitmentSaving"
            :recruitment-error="recruitmentError"
            :member-limit="project.memberLimit"
            :member-limit-saving="memberLimitSaving"
            :member-limit-error="memberLimitError"
            :member-role="project.memberRole"
            @set-recruitment="onSetRecruitment"
            @set-member-limit="onSetMemberLimit"
            @invite="onInvite"
            @decide-application="onMembershipDecision"
            @decide-leave="onLeaveDecision"
            @request-leave="onRequestLeave"
            @remove="onRemove"
          />
          <OutcomesPanel
            v-else-if="tab === 'outcomes'"
            :outcomes="project.outcomes"
            :can-manage="canEditOutcomes"
            @resubmit="onResubmit"
            @submit="onSubmitOutcome"
          />
        </section>
      </template>
    </main>
  </div>
</template>

<script>
import {
  fetchMyProject,
  submitProject,
  decideApplication,
  submitOutcome,
  resubmitOutcome,
  setProjectRecruitment,
  setProjectMemberLimit,
  inviteProjectMember,
  fetchMembershipApplications,
  decideMembershipApplication,
  requestProjectLeave,
  decideProjectLeave,
  removeProjectMember,
} from "@shared/data/my-projects.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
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
    BaseButton,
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
      loading: true,
      tab: "schedule",
      actionError: "",
      recruitmentSaving: false,
      recruitmentError: "",
      memberLimitSaving: false,
      memberLimitError: "",
      declareError: "",
      loadError: "",
    };
  },
  computed: {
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
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.loadError = "";
      this.actionError = "";
      this.recruitmentError = "";
      this.memberLimitError = "";
      this.declareError = "";
      try {
        this.project = await fetchMyProject(this.$route.params.projectId);
        this.membershipApplications =
          this.project && this.project.memberRole === "owner" && this.project.reviewStatus === "approved"
            ? await fetchMembershipApplications(this.project.id)
            : [];
      } catch (e) {
        this.project = null;
        this.membershipApplications = [];
        this.loadError = e.message || this.$t("portal.myProjectManage.loadFailed");
      } finally {
        this.loading = false;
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
        this.declareError = this.$t("portal.myProjectManage.editFailed");
      }
    },
    async onSubmitForReview() {
      this.declareError = "";
      try {
        await submitProject(this.project.id);
        await this.load();
      } catch (e) {
        this.declareError = e.message || this.$t("portal.myProjectManage.submitFailed");
      }
    },
    async onDecide({ id, status }) {
      this.actionError = "";
      try {
        await decideApplication(this.project.id, id, status);
        const a = this.project.applications.find((x) => x.id === id);
        if (a) a.status = status;
      } catch (e) {
        this.actionError = this.$t("portal.myProjectManage.actionFailed");
      }
    },
    async onSetRecruitment(enabled) {
      if (this.recruitmentSaving) return;
      this.recruitmentSaving = true;
      this.recruitmentError = "";
      try {
        await setProjectRecruitment(this.project.id, enabled);
        this.project.memberRecruitmentEnabled = enabled;
      } catch (e) {
        this.recruitmentError = e.message || this.$t("portal.myProjectManage.actionFailed");
      } finally {
        this.recruitmentSaving = false;
      }
    },
    async onSetMemberLimit(memberLimit) {
      if (this.memberLimitSaving) return;
      this.memberLimitSaving = true;
      this.memberLimitError = "";
      try {
        await setProjectMemberLimit(this.project.id, memberLimit);
        await this.load();
      } catch (e) {
        this.memberLimitError = e.message || this.$t("portal.myProjectManage.actionFailed");
      } finally {
        this.memberLimitSaving = false;
      }
    },
    async onInvite(email) {
      await this.runMemberAction(async () => {
        await inviteProjectMember(this.project.id, email);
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
      await this.runMemberAction(async () => {
        await removeProjectMember(this.project.id, id);
        await this.load();
      });
    },
    async runMemberAction(action) {
      this.actionError = "";
      try {
        await action();
      } catch (e) {
        this.actionError = this.$t("portal.myProjectManage.actionFailed");
      }
    },
    async onResubmit(id, payload, done, onProgress) {
      this.actionError = "";
      try {
        const updated = await resubmitOutcome(this.project.id, id, payload, onProgress);
        const outcome = this.project.outcomes.find((item) => item.id === id);
        if (outcome) Object.assign(outcome, updated);
        done();
      } catch (e) {
        this.actionError = this.$t("portal.myProjectManage.actionFailed");
        done(e);
      }
    },
    async onSubmitOutcome(payload, done, onProgress) {
      this.actionError = "";
      try {
        const created = await submitOutcome(this.project.id, payload, onProgress);
        this.project.outcomes.unshift(created);
        done();
      } catch (e) {
        this.actionError = this.$t("portal.myProjectManage.actionFailed");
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
  padding: 4.5rem 2rem 4rem;
}
.manage__back {
  margin-bottom: 1.4rem;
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
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
}
.manage__summary {
  margin-top: 0.6rem;
  font-size: 0.92rem;
  line-height: 1.6;
  opacity: 0.85;
}
.manage__top-actions {
  margin-top: 1rem;
}
.manage__readonly {
  font-size: 0.82rem;
  opacity: 0.6;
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
  scrollbar-width: thin;
}
.manage__tab {
  font-family: inherit;
  font-size: 0.9rem;
  padding: 0.6rem 1rem;
  border: none;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 70%, transparent);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: color 0.2s, border-color 0.2s, transform 0.16s ease;
  flex: 0 0 auto;
  white-space: nowrap;
}
.manage__tab:hover {
  color: var(--pencil);
  transform: translateY(-1px);
}
.manage__tab:active {
  transform: translateY(1px);
}
.manage__tab.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.manage__panel {
  margin-top: 1.6rem;
}
.manage__error {
  font-size: 0.85rem;
  color: var(--danger);
  margin-bottom: 0.8rem;
}
@media (max-width: 36rem) {
  .manage__main {
    padding: 4rem 1.1rem 3rem;
  }
  .manage__back {
    margin-bottom: 1rem;
  }
  .manage__tabs {
    margin-right: -1.1rem;
    padding-right: 1.1rem;
  }
  .manage__tab {
    padding-inline: 0.8rem;
  }
  .manage__panel {
    margin-top: 1.3rem;
  }
}
</style>
