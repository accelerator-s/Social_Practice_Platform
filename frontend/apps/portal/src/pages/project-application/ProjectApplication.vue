<template>
  <div class="registration page">
    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />
    <div v-else-if="loadError" role="alert"><BaseEmpty :text="loadError" /><BaseButton @click="load">{{ $t("portal.common.retry") }}</BaseButton></div>
    <template v-else-if="location">
    <BaseBackLink
      class="back"
      :to="$loc({ name: $routes.portal.projects.detail, params: { projectId: location.id } })"
      >{{ $t("ui.registration.back") }}</BaseBackLink
    >

    <header class="head">
      <HeadingSeparator :caption="location.name" />
      <h1 class="headline">{{ $t("ui.registration.header") }}</h1>
    </header>

    <p v-if="activePoint" class="point-filter">{{ $t("common.activityLocations.filtered", { place: activePoint.address || activePoint.city }) }} <BaseButton variant="outline" @click="clearPointFilter">{{ $t("common.activityLocations.showAll") }}</BaseButton></p>
    <BaseEmpty v-if="!visibleActivities.length" :text="$t('ui.registration.empty')" />

    <div class="layout" v-else-if="visibleActivities.length">
      <aside class="list">
        <button
          v-for="a in visibleActivities"
          :key="a.id"
          class="item"
          :class="{ active: a.id === selected }"
          @click="selectActivity(a.id)"
        >
          <span class="item-title">{{ a.title }}</span>
          <span class="item-date">{{ a.date }}</span>
          <span v-if="a.registrationStatus" class="item-status">
            {{ registrationStatusText(a) }}
          </span>
        </button>
      </aside>

      <BaseCard v-if="current" as="section" class="detail">
        <h2 class="act-title">{{ current.title }}</h2>
        <div class="detail__intro">
          <dl class="facts">
            <div>
              <dt>{{ $t("ui.registration.date") }}</dt>
              <dd>{{ current.date }}</dd>
            </div>
            <div>
              <dt>{{ $t("ui.registration.place") }}</dt>
              <dd><ActivityLocations :activity="current" :project="location" /></dd>
            </div>
            <div>
              <dt>{{ $t("ui.registration.capacity") }}</dt>
              <dd>{{ current.enrolled }} / {{ current.capacity }}</dd>
            </div>
          </dl>
          <p class="act-desc">{{ current.description }}</p>
        </div>

        <div v-if="!isProjectParticipant" class="registration-state">
          <p>{{ $t("portal.projectActivities.membersOnly") }}</p>
        </div>

        <div v-else-if="isActivityEnded(current)" class="registration-state">
          <p>{{ $t("portal.projectActivities.ended") }}</p>
        </div>

        <div v-else-if="hasActiveRegistration(current)" class="registration-state">
          <p>{{ registrationStatusText(current) }}</p>
          <BaseButton
            variant="outline"
            :loading="cancelling"
            @click="cancelCurrentRegistration"
          >
            {{ $t("portal.projectActivities.withdraw") }}
          </BaseButton>
        </div>

        <div v-else-if="isActivityFull(current)" class="registration-state">
          <p>{{ $t("portal.projectActivities.full") }}</p>
        </div>

        <div v-else class="detail__form">
          <ActivityForm :activity="current" @registered="onRegistered" />
        </div>
        <p v-if="actionError" class="registration-error">{{ actionError }}</p>
      </BaseCard>
    </div>
    </template>
  </div>
</template>

<script>
import { buildMapPoints, filterPointActivities } from "@shared/data/map-points.js";
import ActivityLocations from "@shared/components/activities/ActivityLocations.vue";
import {
  cancelRegistration,
  fetchActivities,
  fetchLocation,
} from "@shared/data/api.js";
import { fetchCurrentProjectMembership } from "@shared/data/my-projects.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ActivityForm from "../../components/activities/ActivityForm.vue";

export default {
  name: "ProjectApplication",
  components: {
    ActivityLocations,
    HeadingSeparator,
    BaseBackLink,
    BaseButton,
    BaseCard,
    BaseEmpty,
    BaseLoading,
    ActivityForm,
  },
  data() {
    return {
      location: null,
      activities: [],
      membershipState: null,
      selected: null,
      loading: true,
      loadError: "",
      cancelling: false,
      actionError: "",
    };
  },
  computed: {
    activePoint() {
      if (!this.location) return null;
      return buildMapPoints([this.location]).find((point) => point.id === this.$route.query.pointId) || null;
    },
    visibleActivities() {
      return this.activePoint ? filterPointActivities(this.activePoint, this.location.id, this.activities) : this.activities;
    },
    current() {
      return this.activities.find((a) => a.id === this.selected) || null;
    },
    isProjectParticipant() {
      const status = this.membershipState && this.membershipState.status;
      return ["owner", "active", "leave_requested"].includes(status);
    },
  },
  watch: {
    "$route.params.projectId": "load",
    "$route.query.activityId": "selectRequestedActivity",
    "$route.query.pointId": "selectRequestedActivity",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      const id = this.$route.params.projectId;
      this.loading = true;
      this.loadError = "";
      this.actionError = "";
      try {
        const result = await Promise.all([
          fetchLocation(id),
          fetchActivities(id),
          fetchCurrentProjectMembership(id),
        ]);
        if (id !== this.$route.params.projectId) return;
        [this.location, this.activities, this.membershipState] = result;
        this.selectRequestedActivity();
      } catch (e) {
        if (id !== this.$route.params.projectId) return;
        this.location = null;
        this.loadError = e.message || this.$t("portal.myProjectEdit.loadFailed");
      } finally {
        if (id === this.$route.params.projectId) this.loading = false;
      }
    },
    selectActivity(activityId) {
      this.selected = activityId;
      this.$router.replace({ query: { ...this.$route.query, activityId } }).catch((error) => {
        if (error.name !== "NavigationDuplicated") this.actionError = error.message;
      });
    },
    clearPointFilter() {
      const { pointId, ...query } = this.$route.query;
      this.$router.replace({ query: { ...query, ...(this.selected ? { activityId: this.selected } : {}) } }).catch((error) => { this.actionError = error.message; });
    },
    selectRequestedActivity() {
      if (!this.visibleActivities.length) {
        this.selected = null;
        return;
      }
      const requested = String(this.$route.query.activityId || "");
      this.selected = this.visibleActivities.some((activity) => activity.id === requested)
        ? requested
        : this.visibleActivities[0].id;
      this.actionError = "";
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
    onRegistered(activityId) {
      const activity = this.activities.find((item) => item.id === activityId);
      if (!activity) return;
      activity.registrationStatus = "pending";
      activity.enrolled += 1;
      this.actionError = "";
    },
    async cancelCurrentRegistration() {
      if (this.cancelling || !this.current || !this.hasActiveRegistration(this.current)) return;
      const activity = this.current;
      if (!window.confirm(this.$t("portal.projectActivities.withdrawConfirm"))) return;
      this.cancelling = true;
      this.actionError = "";
      try {
        await cancelRegistration(activity.id);
        activity.registrationStatus = null;
        activity.enrolled = Math.max(0, activity.enrolled - 1);
      } catch (e) {
        this.actionError = e.message;
      } finally {
        this.cancelling = false;
      }
    },
  },
};
</script>

<style scoped>
.point-filter { display: flex; flex-wrap: wrap; align-items: center; gap: 0.75rem; margin-bottom: 1rem; }
.page {
  min-height: 100%;
  padding: var(--page-content-top) 2rem 4rem;
}

.head {
  max-width: 60rem;
  margin: 0 auto 2.4rem;
  text-align: center;
}
.head .heading-separator {
  justify-content: center;
}
.headline {
  font-weight: 700;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.layout {
  max-width: 64rem;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 17rem minmax(0, 1fr);
  gap: 2.8rem;
  align-items: start;
}
.list {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}
.item {
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  padding: 0.8rem 1rem;
  color: var(--ink);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  box-shadow: 0 0.7rem 1.8rem color-mix(in srgb, var(--shadow) 55%, transparent);
  cursor: pointer;
  transition: border-color 0.2s, transform 0.18s ease;
}
.item:not(.active):hover {
  transform: translateX(3px);
}
.item:active {
  transform: translateX(1px) scale(0.99);
}
.item.active {
  border-color: var(--pencil);
}
.item-title {
  font-size: 0.95rem;
}
.item-date {
  font-size: 0.75rem;
  opacity: 0.55;
}
.item-status {
  font-size: 0.75rem;
  color: var(--pencil);
}
.detail {
  padding: 3.45rem 3.25rem 3.9rem;
  --detail-content-inset: 1.35rem;
}
.act-title {
  font-size: 1.4rem;
  margin-bottom: 1.6rem;
  text-align: center;
}
.detail__intro {
  padding-inline: var(--detail-content-inset);
}
.detail__form {
  padding-inline: var(--detail-content-inset);
}
.registration-state {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin: 2rem var(--detail-content-inset) 0;
  padding: 1rem;
  border-top: 1px solid var(--border);
}
.registration-state p {
  font-size: 0.9rem;
  line-height: 1.55;
}
.registration-error {
  margin: 0.8rem var(--detail-content-inset) 0;
  color: var(--danger);
  font-size: 0.85rem;
}
.facts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  column-gap: 0;
  margin: 0 0 1.35rem;
}
.facts > div {
  min-width: 0;
  display: grid;
  grid-template-rows: 1rem auto;
}
.facts dt {
  font-size: 0.875rem;
  color: var(--ink-secondary);
  margin: 0;
  line-height: 1;
}
.facts dd {
  font-size: 0.95rem;
  line-height: 1.35;
  margin: 0.35rem 0 0;
}
.act-desc {
  font-size: 0.95rem;
  line-height: 1.7;
  opacity: 0.85;
  margin: 0;
}
@media (max-width: 48rem) {
  .list {
    display: flex;
    flex-direction: row;
    overflow-x: auto;
    padding-bottom: 0.5rem;
    gap: 0.6rem;
  }
  .item { flex: 0 0 14rem; }
  .layout {
    grid-template-columns: 1fr;
  }
  .detail {
    padding: 2rem 1.35rem 2.3rem;
    --detail-content-inset: 0;
  }
  .detail__intro {
    padding-inline: var(--detail-content-inset);
  }
  .detail__form {
    padding-inline: var(--detail-content-inset);
  }
  .registration-state {
    margin-inline: 0;
    align-items: flex-start;
    flex-direction: column;
  }
  .registration-error {
    margin-inline: 0;
  }
  .facts {
    grid-template-columns: 1fr;
    gap: 0.8rem;
  }
}
</style>
