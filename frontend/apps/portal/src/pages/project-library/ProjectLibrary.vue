<template>
  <div class="library page">
    <header class="head">
      <HeadingSeparator :caption="$t('ui.library.header')" />
      <h1 class="headline">{{ $t("ui.library.headline") }}</h1>
    </header>

    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

    <BaseEmpty v-else-if="!locations.length" :text="$t('ui.library.empty')" />

    <BaseGrid v-else min="16rem" max-width="72rem">
      <ProjectCard
        v-for="loc in locations"
        :key="loc.id"
        :location="loc"
        :activity="activitiesByLocationId[loc.id]"
      />
    </BaseGrid>
  </div>
</template>

<script>
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ProjectCard from "../../components/projects/ProjectCard.vue";
import { fetchAllActivities, fetchLocations } from "@shared/data/api.js";
import { selectPreviewActivity } from "@shared/data/media.js";

export default {
  name: "ProjectLibrary",
  components: { HeadingSeparator, BaseGrid, BaseEmpty, BaseLoading, ProjectCard },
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
  max-width: 76rem;
  margin: 0 auto;
  padding: 4.5rem 2rem 4rem;
}
.head {
  max-width: 72rem;
  margin: 0 auto 2.4rem;
}
.headline {
  font-weight: 700;
  font-size: clamp(1.9rem, 3.4vw, 2.6rem);
  margin-top: 0.6rem;
}
</style>
