<template>
  <div class="library page">
    <header class="head">
      <HeadingSeparator :caption="$t('ui.library.header')" />
      <h1 class="headline">{{ $t("ui.library.headline") }}</h1>
    </header>

    <BaseInput v-model="search" class="library__search" :placeholder="$t('portal.common.searchProjects')" :aria-label="$t('portal.common.searchProjects')" />
    <p v-if="error" role="alert">{{ error }} <BaseButton variant="outline" @click="load">{{ $t("portal.common.retry") }}</BaseButton></p>
    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

    <BaseEmpty v-else-if="!filteredLocations.length" :text="$t('ui.library.empty')" />

    <BaseGrid v-else min="16rem" max-width="72rem">
      <ProjectCard
        v-for="loc in filteredLocations"
        :key="loc.id"
        :location="loc"
        :activity="activitiesByProjectId[loc.id]"
      />
    </BaseGrid>
  </div>
</template>

<script>
import BaseInput from "@shared/components/ui/form/BaseInput.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ProjectCard from "../../components/projects/ProjectCard.vue";
import { fetchAllActivities, fetchLocations } from "@shared/data/api.js";
import { selectPreviewActivity } from "@shared/data/media.js";

export default {
  name: "ProjectLibrary",
  components: { BaseInput, BaseButton, HeadingSeparator, BaseGrid, BaseEmpty, BaseLoading, ProjectCard },
  data() {
    return { locations: [], activitiesByProjectId: {}, loading: true, error: "", search: "" };
  },
  computed: {
    filteredLocations() {
      const query = this.search.trim().toLocaleLowerCase();
      return this.locations.filter((loc) => [loc.name, loc.summary, loc.categoryName,
        ...(loc.locations || []).flatMap((place) => [place.province, place.city])]
        .join(" ").toLocaleLowerCase().includes(query));
    },
  },
  created() { this.load(); },
  methods: {
    async load() {
      this.loading = true;
      this.error = "";
      try {
        this.locations = await fetchLocations();
        this.loading = false;
        const activities = await fetchAllActivities();
        const groups = {};
        for (const activity of activities) {
          if (!activity || !activity.projectId) continue;
          if (!groups[activity.projectId]) groups[activity.projectId] = [];
          groups[activity.projectId].push(activity);
        }
        const previews = {};
        for (const loc of this.locations) previews[loc.id] = selectPreviewActivity(groups[loc.id]);
        this.activitiesByProjectId = previews;
      } catch (e) {
        this.error = e.message || this.$t("portal.myProjectEdit.loadFailed");
      } finally { this.loading = false; }
    },
  },
};
</script>

<style scoped>
.library__search { max-width: 32rem; margin-bottom: 1.4rem; }
.page {
  min-height: 100%;
  max-width: 76rem;
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 4rem;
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
