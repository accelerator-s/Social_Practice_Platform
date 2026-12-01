<template>
  <div class="ws-dash">
    <main class="ws-dash__main">
      <header class="ws-dash__header">
        <div>
          <HeadingSeparator :caption="$t('portal.myProjects.caption')" />
          <h1 class="ws-dash__title">{{ $t("portal.myProjects.title") }}</h1>
        </div>
        <BaseButton class="ws-dash__create" size="md" @click="openCreate">
          <span class="ws-dash__create-icon" aria-hidden="true">+</span>
          {{ $t("portal.myProjects.create") }}
        </BaseButton>
      </header>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <template v-else>
        <BaseGrid class="ws-dash__stats" min="11rem" gap="1rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="8px">
            <p class="ws-dash__stat-num">{{ s.value }}</p>
            <p class="ws-dash__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <section v-if="invitations.length" class="ws-dash__invitations">
          <h2 class="ws-dash__section-title">{{ $t("portal.myProjects.invitations") }}</h2>
          <ul class="ws-dash__invitation-list">
            <li v-for="invitation in invitations" :key="invitation.id" class="ws-dash__invitation">
              <div>
                <router-link
                  class="ws-dash__invitation-link"
                  :to="$loc({ name: $routes.portal.projects.detail, params: { projectId: invitation.projectId } })"
                >{{ invitation.projectName }}</router-link>
                <p>{{ $t("portal.myProjects.invitedByOwner") }}</p>
              </div>
              <div class="ws-dash__invitation-actions">
                <BaseButton size="sm" variant="solid" :disabled="invitationBusy" @click="handleInvitation(invitation.id, true)">
                  {{ $t("portal.myProjects.acceptInvitation") }}
                </BaseButton>
                <BaseButton size="sm" variant="outline" :disabled="invitationBusy" @click="handleInvitation(invitation.id, false)">
                  {{ $t("portal.myProjects.declineInvitation") }}
                </BaseButton>
              </div>
            </li>
          </ul>
        </section>
        <BaseEmpty v-if="!projects.length" :text="$t('portal.myProjects.empty')" icon="flag" />

        <ul v-else class="ws-dash__list">
          <li v-for="p in projects" :key="p.id">
            <BaseCard pad="md" radius="8px" interactive @click="open(p)">
              <div class="ws-dash__row">
                <h2 class="ws-dash__name">{{ p.name }}</h2>
                <StatusTag :status="p.memberRole" />
                <StatusTag :status="p.reviewStatus" />
                <StatusTag v-if="p.reviewStatus === 'approved'" :status="p.status" />
              </div>
              <p class="ws-dash__province">{{ locationLine(p) }}</p>
              <p class="ws-dash__summary">{{ p.summary }}</p>
              <div class="ws-dash__meta">
                <span>{{ $t("portal.myProjects.members", { n: p.members.length }) }}</span>
                <span v-if="pendingActivityApplications(p)">
                  {{
                    $t("portal.myProjects.pendingActivityApplications", {
                      n: pendingActivityApplications(p),
                    })
                  }}
                </span>
                <span v-if="p.pendingMembershipApplications">
                  {{
                    $t("portal.myProjects.pendingMembershipApplications", {
                      n: p.pendingMembershipApplications,
                    })
                  }}
                </span>
                <span>{{ $t("portal.myProjects.outcomes", { n: p.outcomes.length }) }}</span>
              </div>
            </BaseCard>
          </li>
        </ul>
      </template>
    </main>
  </div>
</template>

<script>
import {
  fetchMyProjects,
  fetchMyProjectStats,
  fetchProjectInvitations,
  acceptProjectInvitation,
  declineProjectInvitation,
} from "@shared/data/my-projects.js";
import { locationLineLabel } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import StatusTag from "../../components/my-projects/shell/StatusTag.vue";

export default {
  name: "MyProjects",
  components: {
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseEmpty,
    BaseLoading,
    BaseButton,
    StatusTag,
  },
  data() {
    return { projects: [], stats: null, invitations: [], loading: true, actionError: "", invitationBusy: false };
  },
  computed: {
    statItems() {
      if (!this.stats) return [];
      return [
        { label: this.$t("portal.myProjects.statJoined"), value: this.stats.projectCount },
        { label: this.$t("portal.myProjects.statOngoing"), value: this.stats.ongoingCount },
        { label: this.$t("portal.myProjects.statPendingActivity"), value: this.stats.pendingApplications },
        {
          label: this.$t("portal.myProjects.statPendingMembership"),
          value: this.stats.pendingMembershipApplications || 0,
        },
        { label: this.$t("portal.myProjects.statPendingOutcomes"), value: this.stats.pendingOutcomes },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    locationLine(p) {
      return locationLineLabel(p.locations, (key, params) => this.$t(key, params));
    },
    pendingActivityApplications(project) {
      return project.applications.filter((application) => application.status === "pending").length;
    },
    async load() {
      this.loading = true;
      this.actionError = "";
      try {
      [this.projects, this.stats, this.invitations] = await Promise.all([
        fetchMyProjects(),
        fetchMyProjectStats(),
        fetchProjectInvitations(),
      ]);
      } catch (e) { this.actionError = this.$notify(e.message || this.$t("portal.myProjects.actionFailed")); }
      finally { this.loading = false; }
    },
    async handleInvitation(id, accept) {
      if (this.invitationBusy) return;
      this.invitationBusy = true;
      this.actionError = "";
      try {
        if (accept) await acceptProjectInvitation(id);
        else await declineProjectInvitation(id);
        this.invitations = this.invitations.filter((item) => item.id !== id);
        if (accept) {
          [this.projects, this.stats] = await Promise.all([
            fetchMyProjects(),
            fetchMyProjectStats(),
          ]);
        }
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("portal.myProjects.actionFailed"));
      } finally { this.invitationBusy = false; }
    },
    async navigate(location) {
      this.actionError = "";
      try {
        await this.$router.push(this.$loc(location));
      } catch (e) {
        if (e && e.name === "NavigationDuplicated") return;
        this.actionError = this.$notify(this.$t("portal.myProjects.navigationFailed"));
      }
    },
    open(p) {
      return this.navigate({
        name: this.$routes.workspace.projects.detail,
        params: { projectId: p.id },
      });
    },
    openCreate() {
      return this.navigate({ name: this.$routes.workspace.projects.create });
    },
  },
};
</script>

<style scoped>
.ws-dash {
  position: relative;
  min-height: 100%;
}
.ws-dash__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 4rem;
}
.ws-dash__header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 1.5rem;
}
.ws-dash__title {
  font-weight: 700;
  font-size: clamp(1.8rem, 4vw, 2.8rem);
  margin-top: 0.6rem;
}
/* 实心绿主按钮：左右留白比 md 默认收窄，min-height 定高比默认矮一档。 */
.ws-dash__create {
  flex: 0 0 auto;
  min-height: 2.5rem;
  padding-inline: 1rem;
  border-radius: var(--radius-sm);
  border-color: color-mix(in srgb, var(--pencil) 95%, var(--surface));
  background-color: color-mix(in srgb, var(--pencil) 95%, var(--surface));
  font-weight: 600;
  white-space: nowrap;
}
.ws-dash__create-icon {
  font-size: 1.25rem;
  font-weight: 400;
  line-height: 1;
}
.ws-dash__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.ws-dash__stats {
  margin-top: 1.8rem;
}
.ws-dash__stat-num {
  font-weight: 700;
  font-size: 1.8rem;
  color: var(--pencil);
}
.ws-dash__stat-label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.2rem;
}
.ws-dash__invitations {
  margin-top: 2rem;
}
.ws-dash__section-title {
  font-size: 1.1rem;
  margin-bottom: 0.8rem;
}
.ws-dash__invitation-list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.ws-dash__invitation {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.9rem 0;
  border-bottom: 1px solid var(--border);
}
/* 接受前先能看项目介绍，项目名直接链到公开详情页。 */
.ws-dash__invitation-link {
  font-weight: 600;
  color: var(--ink);
  text-decoration: underline;
  text-decoration-color: var(--border);
  text-underline-offset: 3px;
  transition: color 0.18s ease, text-decoration-color 0.18s ease;
}
.ws-dash__invitation-link:hover {
  color: var(--pencil);
  text-decoration-color: var(--pencil);
}
.ws-dash__invitation p {
  margin-top: 0.2rem;
  font-size: 0.8rem;
  opacity: 0.65;
}
.ws-dash__invitation-actions {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.ws-dash__error {
  color: var(--danger);
  font-size: 0.85rem;
  margin-top: 0.7rem;
}
.ws-dash__list {
  margin-top: 2rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  list-style: none;
}
.ws-dash__row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
}
.ws-dash__name {
  font-size: 1.2rem;
}
.ws-dash__province {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.3rem;
}
.ws-dash__summary {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
  margin-top: 0.5rem;
}
.ws-dash__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  margin-top: 0.8rem;
  font-size: 0.8rem;
  opacity: 0.65;
}
@media (max-width: 36rem) {
  .ws-dash__main {
    padding: var(--page-content-top) 1.1rem 3rem;
  }
  .ws-dash__header {
    align-items: stretch;
    flex-direction: column;
    gap: 1.25rem;
  }
  .ws-dash__create {
    width: 100%;
  }
  .ws-dash__title {
    font-size: 2rem;
  }
  .ws-dash__stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0.6rem;
    margin-top: 1.4rem;
  }
  .ws-dash__invitation {
    align-items: flex-start;
    flex-direction: column;
  }
  .ws-dash__invitation-actions {
    width: 100%;
  }
  .ws-dash__list {
    margin-top: 1.5rem;
  }
}
</style>
