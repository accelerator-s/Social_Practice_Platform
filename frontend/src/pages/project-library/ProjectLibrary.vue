<template>
  <div class="library page">
    <header class="head">
      <HeadingSeparator :caption="$t('ui.library.header')" />
      <h1 class="headline">{{ $t("ui.library.headline") }}</h1>
    </header>

    <p class="empty" v-if="!loading && !locations.length">
      {{ $t("ui.library.empty") }}
    </p>

    <div class="grid" v-else>
      <ProjectCard
        v-for="loc in locations"
        :key="loc.id"
        :location="loc"
        :activity="activitiesByLocationId[loc.id]"
      />
    </div>
  </div>
</template>

<script>
import HeadingSeparator from "../../components/content-blocks/HeadingSeparator.vue";
import ProjectCard from "../../components/projects/ProjectCard.vue";
import { fetchAllActivities, fetchLocations } from "../../data/api.js";
import { selectPreviewActivity } from "../../data/media.js";

export default {
  name: "ProjectLibrary",
  components: { HeadingSeparator, ProjectCard },
  data() {
    return { locations: [], activitiesByLocationId: {}, loading: true };
  },
  async created() {
    const locations = await fetchLocations();
    const activities = await fetchAllActivities(locations.map((loc) => loc.id));
    const groups = {};
    for (const activity of activities) {
      if (!activity || !activity.locationId) continue;
      if (!groups[activity.locationId]) groups[activity.locationId] = [];
      groups[activity.locationId].push(activity);
    }
    const activitiesByLocationId = {};
    for (const loc of locations) {
      activitiesByLocationId[loc.id] = selectPreviewActivity(groups[loc.id]);
    }
    this.locations = locations;
    this.activitiesByLocationId = activitiesByLocationId;
    this.loading = false;
  },
};
</script>

<style scoped>
.page {
  min-height: 100%;
  padding: 6rem 2rem 4rem;
}
.head {
  max-width: 60rem;
  margin: 0 auto 2.4rem;
}
.headline {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.grid {
  max-width: 60rem;
  margin: 0 auto;
  display: grid;
  gap: 1.6rem;
  grid-template-columns: repeat(auto-fill, minmax(16rem, 1fr));
}
.empty {
  text-align: center;
  opacity: 0.6;
  margin-top: 3rem;
}
</style>
