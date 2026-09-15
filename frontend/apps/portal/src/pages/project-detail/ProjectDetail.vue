<template>
  <div class="detail page">
    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />
    <div v-else-if="loadError" role="alert"><BaseEmpty :text="loadError" /><BaseButton @click="load">{{ $t("portal.common.retry") }}</BaseButton></div>
    <template v-else-if="location">
    <BaseBackLink class="back" :to="$loc({ name: $routes.portal.home, query: { map: '1' } })">{{
      $t("ui.detail.back") }}</BaseBackLink>

    <header class="head">
      <p class="province">{{ locationLine }}</p>
      <h1 class="name">{{ location.name }}</h1>
      <p class="summary">{{ location.summary }}</p>
    </header>

    <article class="content">
      <MarkdownView :source="location.content" />
    </article>

    <section v-if="activities.length" class="project-activities">
      <div class="project-activities__head">
        <div>
          <p class="project-activities__caption">ACTIVITIES</p>
          <h2>{{ $t("portal.projectActivities.title") }}</h2>
        </div>
        <p v-if="!isProjectParticipant" class="project-activities__hint">
          {{ $t("portal.projectActivities.membersOnly") }}
        </p>
      </div>

      <ul class="project-activities__list">
        <li v-for="activity in activities" :key="activity.id">
          <div class="project-activities__info">
            <h3>{{ activity.title }}</h3>
            <p>
              {{ activity.date }}<template v-if="activity.endDate"> ~ {{ activity.endDate }}</template>

            </p>
            <ActivityLocations :activity="activity" :project="location" />
            <p>
              <template v-if="activity.capacity > 0">
                {{ activity.enrolled }} / {{ activity.capacity }}
              </template>
              <template v-else>{{ $t("portal.projectActivities.unlimited") }}</template>
            </p>
            <p v-if="activity.description" class="project-activities__description">
              {{ activity.description }}
            </p>
          </div>

          <div class="project-activities__action">
            <span v-if="hasActiveRegistration(activity)" class="project-activities__status">
              {{ registrationStatusText(activity) }}
            </span>
            <BaseButton
              v-if="hasActiveRegistration(activity) && !isActivityEnded(activity)"
              variant="outline"
              size="sm"
              :loading="cancellingActivityId === activity.id"
              @click="cancelActivityRegistration(activity)"
            >
              {{ $t("portal.projectActivities.withdraw") }}
            </BaseButton>
            <BaseButton
              v-else-if="!hasActiveRegistration(activity)"
              size="sm"
              :disabled="!canOpenRegistration(activity)"
              @click="openRegistration(activity)"
            >
              {{ activityActionLabel(activity) }}
            </BaseButton>
          </div>
        </li>
      </ul>
      <p v-if="registrationError" class="project-activities__error">{{ registrationError }}</p>
    </section>

    <nav v-if="location.hasResults" class="cta-row">
      <router-link
        class="cta"
        :to="$loc({ name: $routes.portal.projects.results, params: { projectId: location.id } })"
        >{{ $t("ui.detail.results") }}</router-link
      >
    </nav>

    <section v-if="showMembership" class="membership">
      <div class="membership__head">
        <div>
          <h2>{{ $t("portal.projectMembership.title") }}</h2>
          <p>{{ $t(membershipMessageKey) }}</p>
        </div>
        <StatusTag :status="membershipTagStatus" />
      </div>
      <template v-if="membershipState.canApply">
        <textarea
          v-model.trim="membershipNote"
          :placeholder="$t('portal.projectMembership.notePlaceholder')"
          maxlength="500"
        />
        <BaseButton
          variant="solid"
          :loading="membershipSubmitting"
          @click="applyMembership"
        >
          {{ $t(membershipActionKey) }}
        </BaseButton>
      </template>
      <p v-if="membershipError" class="membership__error">{{ membershipError }}</p>
    </section>
    </template>
  </div>
</template>

<script>
import ActivityLocations from "@shared/components/activities/ActivityLocations.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import {
  cancelRegistration,
  fetchActivities,
  fetchLocation,
} from "@shared/data/api.js";
import {
  applyProjectMembership,
  fetchCurrentProjectMembership,
} from "@shared/data/my-projects.js";
import { locationLineLabel } from "@shared/data/schema.js";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import StatusTag from "../../components/my-projects/shell/StatusTag.vue";
import MarkdownView from "@shared/components/markdown/MarkdownView.vue";

export default {
  name: "ProjectDetail",
  components: {
    ActivityLocations,
    BaseLoading, BaseEmpty,
    MarkdownView,
    BaseBackLink,
    BaseButton,
    StatusTag,
  },
  data() {
    return {
      location: null,
      loading: true,
      loadError: "",
      activities: [],
      membershipState: null,
      membershipNote: "",
      membershipSubmitting: false,
      membershipError: "",
      registrationError: "",
      cancellingActivityId: null,
    };
  },
  computed: {
    locationLine() {
      return locationLineLabel(this.location.locations, (key, params) => this.$t(key, params));
    },
    showMembership() {
      if (!this.location || !this.membershipState) return false;
      return this.location.memberRecruitmentEnabled || this.membershipState.status !== "none";
    },
    membershipTagStatus() {
      if (this.membershipState.canApply) return "recruiting";
      return this.membershipState.status === "none" ? "closed" : this.membershipState.status;
    },
    membershipMessageKey() {
      const state = this.membershipState;
      if (!state) return "portal.projectMembership.unavailable";
      if (state.canApply && state.status !== "none") return "portal.projectMembership.reapplyHint";
      if (state.canApply) return "portal.projectMembership.openHint";
      if (state.status === "owner") return "portal.projectMembership.owner";
      if (state.status === "active") return "portal.projectMembership.active";
      if (state.status === "leave_requested") return "portal.projectMembership.leaveRequested";
      if (state.status === "pending" && state.requestType === "invitation") {
        return "portal.projectMembership.pendingInvitation";
      }
      if (state.status === "pending") return "portal.projectMembership.pendingApplication";
      return "portal.projectMembership.unavailable";
    },
    membershipActionKey() {
      return this.membershipState.status === "none"
        ? "portal.projectMembership.apply"
        : "portal.projectMembership.reapply";
    },
    isProjectParticipant() {
      const status = this.membershipState && this.membershipState.status;
      return ["owner", "active", "leave_requested"].includes(status);
    },
  },
  watch: {
    "$route.params.projectId": "load",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      const projectId = this.$route.params.projectId;
      this.loading = true;
      this.loadError = "";
      try {
      const result = await Promise.all([
        fetchLocation(projectId),
        fetchCurrentProjectMembership(projectId),
        fetchActivities(projectId),
      ]);
      if (projectId !== this.$route.params.projectId) return;
      [this.location, this.membershipState, this.activities] = result;
      this.membershipNote = "";
      this.membershipError = "";
      this.registrationError = "";
      } catch (e) {
        if (projectId !== this.$route.params.projectId) return;
        this.location = null;
        this.loadError = e.message || this.$t("portal.myProjectEdit.loadFailed");
      } finally {
        if (projectId === this.$route.params.projectId) this.loading = false;
      }
    },
    async applyMembership() {
      this.membershipSubmitting = true;
      this.membershipError = "";
      try {
        const membership = await applyProjectMembership(this.location.id, this.membershipNote);
        this.membershipState = {
          status: membership.status,
          requestType: membership.requestType,
          canApply: false,
        };
        this.membershipNote = "";
      } catch (e) {
        this.membershipError = e.message;
      } finally {
        this.membershipSubmitting = false;
      }
    },
    hasActiveRegistration(activity) {
      return !!activity && ["pending", "approved"].includes(activity.registrationStatus);
    },
    registrationStatusText(activity) {
      return activity && activity.registrationStatus === "approved"
        ? this.$t("portal.projectActivities.approved")
        : this.$t("portal.projectActivities.pending");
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
      return this.isProjectParticipant
        && !this.isActivityEnded(activity)
        && !this.isActivityFull(activity);
    },
    activityActionLabel(activity) {
      if (!this.isProjectParticipant) return this.$t("portal.projectActivities.membersOnlyShort");
      if (this.isActivityEnded(activity)) return this.$t("portal.projectActivities.ended");
      if (this.isActivityFull(activity)) return this.$t("portal.projectActivities.full");
      return this.$t("portal.projectActivities.signup");
    },
    openRegistration(activity) {
      if (!this.isProjectParticipant) {
        this.registrationError = this.$t("portal.projectActivities.membersOnly");
        return;
      }
      if (!activity || !this.canOpenRegistration(activity)) return;
      this.$router.push(this.$loc({
        name: this.$routes.portal.projects.apply,
        params: { projectId: this.location.id },
        query: { activityId: activity.id },
      }));
    },
    async cancelActivityRegistration(activity) {
      if (!this.hasActiveRegistration(activity)) return;
      if (!window.confirm(this.$t("portal.projectActivities.withdrawConfirm"))) return;
      this.cancellingActivityId = activity.id;
      this.registrationError = "";
      try {
        await cancelRegistration(activity.id);
        activity.registrationStatus = null;
        activity.enrolled = Math.max(0, activity.enrolled - 1);
      } catch (e) {
        this.registrationError = e.message;
      } finally {
        this.cancellingActivityId = null;
      }
    },
  },
};
</script>

<style scoped>
.page {
  min-height: 100%;
  padding: var(--page-content-top) 2rem 5rem;
}

.head {
  max-width: 60rem;
  margin: 0 auto 2.4rem;
  text-align: center;
}
.province {
  font-size: 0.85rem;
  letter-spacing: 0.2em;
  opacity: 0.6;
}
.name {
  font-weight: 700;
  font-size: clamp(2.4rem, 5vw, 3.6rem);
  margin: 0.4rem 0 0.8rem;
}
.summary {
  font-size: 1rem;
  opacity: 0.85;
  line-height: 1.7;
}
.content {
  max-width: 60rem;
  margin: 0 auto;
  background: var(--surface);
  padding: 2.4rem 3rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  box-shadow: 0 1.1rem 3rem var(--shadow);
}
.project-activities {
  max-width: 60rem;
  margin: 2.4rem auto 0;
}
.project-activities__head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1rem;
}
.project-activities__caption {
  font-size: 0.72rem;
  color: var(--pencil);
}
.project-activities__head h2 {
  margin-top: 0.2rem;
  font-size: 1.4rem;
}
.project-activities__hint {
  max-width: 24rem;
  font-size: 0.82rem;
  line-height: 1.5;
  opacity: 0.68;
  text-align: right;
}
.project-activities__list {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  list-style: none;
}
.project-activities__list > li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem 1.2rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
}
.project-activities__info {
  min-width: 0;
}
.project-activities__info h3 {
  font-size: 1rem;
}
.project-activities__info p {
  margin-top: 0.25rem;
  font-size: 0.78rem;
  line-height: 1.45;
  opacity: 0.62;
}
.project-activities__info .project-activities__description {
  max-width: 42rem;
  font-size: 0.86rem;
  opacity: 0.82;
}
.project-activities__action {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  flex-shrink: 0;
}
.project-activities__status {
  font-size: 0.78rem;
  color: var(--pencil);
}
.project-activities__error {
  margin-top: 0.75rem;
  color: var(--danger);
  font-size: 0.85rem;
}
.cta-row {
  max-width: 60rem;
  margin: 2.4rem auto 0;
  display: flex;
  gap: 1rem;
  justify-content: center;
  flex-wrap: wrap;
}
.cta {
  padding: 0.7rem 1.6rem;
  border: 1px solid var(--pencil);
  color: var(--pencil);
  border-radius: var(--radius-sm);
  letter-spacing: 0.1em;
  font-size: 0.9rem;
  transition: background 0.2s, color 0.2s;
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.cta:hover {
  background: var(--pencil);
  color: var(--on-accent);
}

@media (max-width: 48rem) {
  .content {
    padding: 1.5rem 1.2rem;
  }
  .project-activities__head {
    align-items: flex-start;
    flex-direction: column;
  }
  .project-activities__hint {
    text-align: left;
  }
  .project-activities__list > li {
    align-items: flex-start;
    flex-direction: column;
  }
  .project-activities__action {
    width: 100%;
    justify-content: space-between;
  }
}
.membership {
  max-width: 42rem;
  margin: 2.5rem auto 0;
  padding-top: 1.5rem;
  border-top: 1px solid var(--border);
}
.membership h2 {
  font-size: 1.1rem;
}
.membership__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 0.9rem;
}
.membership__head p {
  margin-top: 0.35rem;
  font-size: 0.84rem;
  line-height: 1.55;
  opacity: 0.7;
}
.membership textarea {
  display: block;
  width: 100%;
  min-height: 6rem;
  resize: vertical;
  margin-bottom: 0.8rem;
  padding: 0.7rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink);
  font: inherit;
}
.membership__error {
  margin-top: 0.6rem;
  color: var(--danger);
  font-size: 0.85rem;
}</style>
