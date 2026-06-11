<template>
  <div class="results page" v-if="location">
    <router-link
      class="back"
      :to="{ name: 'ProjectDetail', params: { id: location.id } }"
      >← {{ $t("ui.results.back") }}</router-link
    >

    <header class="head">
      <HeadingSeparator :caption="location.name" />
      <h1 class="headline">{{ $t("ui.results.header") }}</h1>
    </header>

    <p class="empty" v-if="!loading && !results.length">
      {{ $t("ui.results.empty") }}
    </p>

    <div class="grid" v-else>
      <ResultCard v-for="r in results" :key="r.id" :result="r" />
    </div>
  </div>
</template>

<script>
import { fetchLocation, fetchResults } from "../../data/api.js";
import HeadingSeparator from "../../components/content-blocks/HeadingSeparator.vue";
import ResultCard from "../../components/results/ResultCard.vue";

export default {
  name: "ResultsGallery",
  components: { HeadingSeparator, ResultCard },
  data() {
    return { location: null, results: [], loading: true };
  },
  watch: {
    "$route.params.id": "load",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      const id = this.$route.params.id;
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
.grid {
  max-width: 60rem;
  margin: 0 auto;
  display: grid;
  gap: 1.6rem;
  grid-template-columns: repeat(auto-fill, minmax(15rem, 1fr));
}
.empty {
  text-align: center;
  opacity: 0.6;
  margin-top: 3rem;
}
</style>
