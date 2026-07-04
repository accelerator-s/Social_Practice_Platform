<template>
  <div class="results page" v-if="location">
    <router-link
      class="back"
      :to="$loc({ name: $routes.portal.projects.detail, params: { projectId: location.id } })"
      >{{ $t("ui.results.back") }}</router-link
    >

    <header class="head">
      <HeadingSeparator :caption="location.name" />
      <h1 class="headline">{{ $t("ui.results.header") }}</h1>
    </header>

    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

    <BaseEmpty v-else-if="!results.length" :text="$t('ui.results.empty')" />

    <BaseGrid v-else min="15rem" max-width="60rem">
      <ResultCard v-for="r in results" :key="r.id" :result="r" />
    </BaseGrid>
  </div>
</template>

<script>
import { fetchLocation, fetchResults } from "@shared/data/api.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ResultCard from "../../components/results/ResultCard.vue";

export default {
  name: "ResultDetail",
  components: { HeadingSeparator, BaseGrid, BaseEmpty, BaseLoading, ResultCard },
  data() {
    return { location: null, results: [], loading: true };
  },
  watch: {
    "$route.params.projectId": "load",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      const id = this.$route.params.projectId;
      this.loading = true;
      [this.location, this.results] = await Promise.all([
        fetchLocation(id),
        fetchResults(id),
      ]);
      this.loading = false;
    },
  },
};
</script>

<style scoped>
.page {
  min-height: 100%;
  padding: 6rem 2rem 4rem;
}
.back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 2rem;
}
.back:hover {
  opacity: 1;
  color: var(--pencil);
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
</style>
