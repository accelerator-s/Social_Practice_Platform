<template>
  <div class="detail page">
    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />
    <div v-else-if="loadError" role="alert"><BaseEmpty :text="loadError" /><BaseButton @click="load">{{ $t("portal.common.retry") }}</BaseButton></div>
    <template v-else-if="location">
    <BaseBackLink class="back" :to="backRoute">{{ $t(fromLibrary ? "ui.detail.backToLibrary" : "ui.detail.back") }}</BaseBackLink>

    <header class="head">
      <p class="province">{{ locationLine }}</p>
      <h1 class="name">{{ location.name }}</h1>
      <ExpandableText v-if="location.summary" :text="location.summary" class="summary" />
    </header>



    <section v-if="showMembership" id="membership" class="membership">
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
          size="sm"
          :loading="membershipSubmitting"
          @click="applyMembership"
        >
          {{ $t(membershipActionKey) }}
        </BaseButton>
      </template>
    </section>

    <section class="project-activities" id="activities">
      <h2>{{ $t("portal.projectActivities.title") }}</h2>
      <ActivityRegistrationPanel :project-id="location.id" :key="location.id" />
    </section>
    <section v-if="location.content" class="content">
      <h2>{{ $t('portal.projectActivities.introduction') }}</h2>
      <ExpandableText :text="location.content" preview-height="6em"><MarkdownView :source="location.content" /></ExpandableText>
    </section>


    <nav v-if="location.hasResults" class="cta-row">
      <router-link
        class="cta"
        :to="$loc({ name: $routes.portal.projects.results, params: { projectId: location.id } })"
        >{{ $t("ui.detail.results") }}</router-link
      >
    </nav>


    </template>
  </div>
</template>

<script>
import ExpandableText from "@shared/components/ui/ExpandableText.vue";
import ActivityRegistrationPanel from "@shared/components/activities/ActivityRegistrationPanel.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import {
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
    ActivityRegistrationPanel,
    ExpandableText,
    BaseLoading, BaseEmpty,
    MarkdownView,
    BaseBackLink,
    BaseButton,
    StatusTag,
  },
  // 从项目库点进来的要回到项目库，其余入口（地图、通知、直链）回地图。
  beforeRouteEnter(to, from, next) {
    next((vm) => { vm.fromLibrary = from.name === vm.$routes.portal.projects.list; });
  },
  data() {
    return {
      fromLibrary: false,
      location: null,
      loading: true,
      loadError: "",
      activities: [],
      membershipState: null,
      membershipNote: "",
      membershipSubmitting: false,
      membershipError: "",
    };
  },
  computed: {
    backRoute() {
      return this.fromLibrary
        ? this.$loc({ name: this.$routes.portal.projects.list })
        : this.$loc({ name: this.$routes.portal.home, query: { map: "1" } });
    },
    locationLine() {
      return locationLineLabel(this.location.locations, (key, params) => this.$t(key, params));
    },
    showMembership() {
      if (!this.location || !this.membershipState || this.isProjectParticipant) return false;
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
      } catch (e) {
        if (projectId !== this.$route.params.projectId) return;
        this.location = null;
        this.loadError = this.$notify(e.message || this.$t("portal.myProjectEdit.loadFailed"));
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
        this.membershipError = this.$notify(e.message);
      } finally {
        this.membershipSubmitting = false;
      }
    },

  },
};
</script>

<style scoped>
.project-activities > h2,.content > h2 { font-size: 1.15rem; line-height: 1.5; margin-bottom: 1rem; }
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
  margin: 1.5rem auto 0;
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
  .page { padding-inline:1rem; }
  .content {
    padding: 1.5rem 1.2rem;
  }

}
.membership {
  max-width: 60rem;
  margin: 1.5rem auto;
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
  margin-top: 0.5rem;
  font-size: 0.84rem;
  line-height: 1.75;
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
  line-height: 1.75;
}
.membership__error {
  margin-top: 0.6rem;
  color: var(--danger);
  font-size: 0.85rem;
}</style>
