<template>
  <div class="pub-results">
    <main class="pub-results__main">
      <HeadingSeparator :caption="$t('portal.publicResults.caption')" />
      <h1 class="pub-results__title">{{ $t("portal.publicResults.title") }}</h1>
      <p class="pub-results__note">{{ $t("portal.publicResults.note") }}</p>

      <div class="pub-results__views" role="tablist" :aria-label="$t('portal.publicResults.viewLabel')">
        <button
          v-for="view in views"
          :key="view.value"
          type="button"
          role="tab"
          class="pub-results__view"
          :class="{ 'is-active': view.value === viewMode }"
          :aria-selected="view.value === viewMode ? 'true' : 'false'"
          @click="setViewMode(view.value)"
        >
          {{ view.label }}
        </button>
      </div>

      <section v-if="viewMode === 'project'" class="pub-results__project-browser">
        <template v-if="!selectedProject">
          <div class="pub-results__search">
            <BaseIcon name="search" :size="18" />
            <input
              v-model.trim="projectQuery"
              class="pub-results__search-input"
              type="search"
              :aria-label="$t('portal.publicResults.projectSearchLabel')"
              :placeholder="$t('portal.publicResults.projectSearchPlaceholder')"
            />
          </div>

          <BaseLoading v-if="projectsLoading" :text="$t('portal.common.loading')" />
          <template v-else-if="projectsError" />
          <BaseEmpty
            v-else-if="!matchingProjects.length"
            :text="projectQuery
              ? $t('portal.publicResults.noMatchingProjects')
              : $t('portal.publicResults.noProjects')"
            icon="search"
          />
          <ul v-else class="pub-results__project-list">
            <li v-for="project in matchingProjects" :key="project.id">
              <button type="button" class="pub-results__project-option" @click="selectProject(project)">
                <span>
                  <strong>{{ project.name }}</strong>
                  <small>{{ projectPlace(project) }}</small>
                </span>
                <BaseIcon name="arrow-right" :size="17" />
              </button>
            </li>
          </ul>
        </template>

        <div v-else class="pub-results__selected-project">
          <div>
            <p>{{ $t("portal.publicResults.projectResultsFor") }}</p>
            <h2>{{ selectedProject.name }}</h2>
            <span>
              {{ projectPlace(selectedProject) }}
              <template v-if="!loading && !resultsError">
                · {{ $t("portal.publicResults.projectResultsCount", { n: total }) }}
              </template>
            </span>
          </div>
          <BaseButton variant="outline" size="sm" :disabled="loading" @click="clearProject">
            {{ $t("portal.publicResults.reselectProject") }}
          </BaseButton>
        </div>
      </section>

      <div v-if="canShowResults" class="pub-results__tools">
        <div class="pub-results__search">
          <BaseIcon name="search" :size="18" />
          <input v-model="query" class="pub-results__search-input" type="search" maxlength="120"
            :aria-label="$t('outcome.catalogSearch')" :placeholder="$t('outcome.catalogSearch')"
            @input="scheduleSearch" @keydown.enter.prevent="load(1)" />
        </div>
        <BaseSelect
          class="pub-results__sort"
          :value="sort"
          :options="sortOptions"
          :aria-label="$t('outcome.order')"
          @input="changeSort"
        />
      </div>
      <div v-if="canShowResults" class="pub-results__filters" role="tablist">
        <button
          v-for="f in filters"
          :key="f.value"
          type="button"
          class="pub-results__filter"
          :class="{ 'is-active': f.value === type }"
          @click="setType(f.value)"
        >
          {{ f.label }}
        </button>
      </div>

      <BaseLoading v-if="canShowResults && loading" :text="$t('portal.common.loading')" />

      <BaseButton v-else-if="canShowResults && resultsError" variant="outline" @click="load(page)">{{ $t('outcome.retry') }}</BaseButton>

      <BaseEmpty
        v-else-if="canShowResults && !results.length"
        :text="query.trim() ? $t('outcome.noMatch') : viewMode === 'project'
          ? $t('portal.publicResults.projectEmpty')
          : $t('portal.publicResults.empty')"
        icon="image"
      />

      <template v-else-if="canShowResults">
        <OutcomeGroups v-if="viewMode === 'project'" :items="results" />
        <BaseGrid v-else min="15rem" max-width="60rem">
          <ResultGalleryCard v-for="r in results" :key="r.id" :result="r" />
        </BaseGrid>
        <BasePagination
          :page="page"
          :total="total"
          :page-size="pageSize"
          @change="load"
        />
      </template>
    </main>
  </div>
</template>

<script>
import OutcomeGroups from "../../components/results/OutcomeGroups.vue";
import { searchResults, fetchLocations } from "@shared/data/api.js";
import { formatLocationSummary } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseSelect from "@shared/components/ui/form/BaseSelect.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BasePagination from "@shared/components/ui/BasePagination.vue";
import ResultGalleryCard from "../../components/results/ResultGalleryCard.vue";

const FILTERS = [
  { labelKey: "portal.publicResults.filterAll", value: "all" },
  { labelKey: "portal.publicResults.filterImage", value: "image" },
  { labelKey: "portal.publicResults.filterVideo", value: "video" },
  { labelKey: "outcome.article", value: "article" },
  { labelKey: "outcome.text", value: "text" },
  { labelKey: "outcome.link", value: "link" },
];

const VIEWS = [
  { labelKey: "portal.publicResults.viewAll", value: "all" },
  { labelKey: "portal.publicResults.viewByProject", value: "project" },
];

export default {
  name: "PublicResults",
  components: {
    OutcomeGroups,
    HeadingSeparator,
    BaseButton,
    BaseGrid,
    BaseEmpty,
    BaseIcon,
    BaseSelect,
    BaseLoading,
    BasePagination,
    ResultGalleryCard,
  },
  data() {
    return {
      results: [],
      loading: true,
      resultsError: "",
      type: "all",
      page: 1,
      pageSize: 6,
      viewMode: "all",
      projects: [],
      projectsLoaded: false,
      projectsLoading: false,
      projectsError: "",
      projectQuery: "",
      selectedProject: null,
      query: "",
      sort: "newest",
      total: 0,
      requestId: 0,
    };
  },
  computed: {
    views() {
      return VIEWS.map((view) => ({
        value: view.value,
        label: this.$t(view.labelKey),
      }));
    },
    filters() {
      return FILTERS.map((f) => ({ value: f.value, label: this.$t(f.labelKey) }));
    },
    sortOptions() {
      return [
        { value: "newest", label: this.$t("outcome.newest") },
        { value: "oldest", label: this.$t("outcome.oldest") },
      ];
    },
    canShowResults() {
      return this.viewMode === "all" || !!this.selectedProject;
    },
    matchingProjects() {
      const query = this.projectQuery.toLocaleLowerCase();
      if (!query) return this.projects;
      return this.projects.filter((project) => [
        project.name,
        ...(project.locations || []).flatMap((location) => [location.province, location.city]),
      ].some((value) => String(value || "").toLocaleLowerCase().includes(query)));
    },
  },
  created() {
    this.load();
  },
  beforeDestroy() {
    clearTimeout(this.searchTimer);
    this.requestId++;
  },
  methods: {
    scheduleSearch() {
      clearTimeout(this.searchTimer);
      this.requestId++;
      this.searchTimer = setTimeout(() => this.load(1), 300);
    },
    async load(page = 1) {
      clearTimeout(this.searchTimer);
      const request = ++this.requestId;
      this.loading = true;
      this.resultsError = "";
      try {
        const params = { page, size: this.pageSize, q: this.query.trim(), type: this.type, sort: this.sort };
        if (this.selectedProject) params.projectId = this.selectedProject.id;
        const result = await searchResults(params);
        if (request !== this.requestId) return;
        if (!result.items.length && page > 1) return this.load(Math.max(1, Math.ceil(result.total / this.pageSize)));
        this.page = page;
        this.results = result.items;
        this.total = result.total;
      } catch (error) {
        if (request === this.requestId) this.resultsError = this.$notify(error.message || this.$t("portal.publicResults.resultsLoadFailed"));
      } finally {
        if (request === this.requestId) this.loading = false;
      }
    },
    setType(value) {
      this.type = value;
      this.load(1);
    },
    changeSort(value) {
      if (value === this.sort) return;
      this.sort = value;
      this.load(1);
    },
    setViewMode(value) {
      if (this.viewMode === value) return;
      this.viewMode = value;
      this.clearProject();
      if (value === "project") this.loadProjects();
      else this.load();
    },
    async loadProjects() {
      if (this.projectsLoaded || this.projectsLoading) return;
      this.projectsLoading = true;
      this.projectsError = "";
      try {
        const projects = await fetchLocations();
        this.projects = projects.filter((project) => project.hasResults);
        this.projectsLoaded = true;
      } catch (error) {
        this.projectsError = this.$notify(error.message || this.$t("portal.publicResults.projectsLoadFailed"));
      } finally {
        this.projectsLoading = false;
      }
    },
    selectProject(project) {
      this.selectedProject = project;
      this.load(1);
    },
    clearProject() {
      clearTimeout(this.searchTimer);
      this.requestId++;
      this.selectedProject = null;
      this.query = "";
      this.results = [];
      this.total = 0;
      this.loading = false;
      this.resultsError = "";
      this.projectQuery = "";
      this.type = "all";
      this.page = 1;
    },
    projectPlace(project) {
      const { province, city, extraCount } = formatLocationSummary(project && project.locations);
      const values = [province, city]
        .filter(Boolean)
        .filter((value, index, all) => all.indexOf(value) === index);
      if (!values.length) return this.$t("portal.publicResults.placeUnknown");
      const place = values.join(" · ");
      return extraCount > 0 ? this.$t("common.location.summary", { place, count: extraCount + 1, more: extraCount }) : place;
    },
  },
};
</script>

<style scoped>
.pub-results {
  position: relative;
  min-height: 100%;
}
.pub-results__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 4rem;
}
.pub-results__title {
  font-weight: 700;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.pub-results__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.pub-results__views {
  display: inline-grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  margin-top: 1.8rem;
  padding: 0.2rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--placeholder);
}
.pub-results__view {
  min-width: 7.5rem;
  padding: 0.5rem 0.9rem;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: var(--ink-secondary);
  font-family: inherit;
  font-size: 0.84rem;
  cursor: pointer;
  transition: transform 0.16s ease;
}
.pub-results__view:not(.is-active):hover {
  transform: scale(1.02);
}
.pub-results__view:active {
  transform: scale(0.97);
}
.pub-results__view.is-active {
  background: var(--surface);
  color: var(--ink);
  box-shadow: 0 1px 3px var(--shadow);
}
.pub-results__project-browser {
  margin-top: 1.5rem;
  max-width: 60rem;
}
.pub-results__tools { display: flex; flex-wrap: wrap; max-width: 60rem; gap: .65rem; margin: 1rem 0; }
.pub-results__tools .pub-results__search { flex: 1 1 16rem; min-width: 0; }
.pub-results__sort { flex: 0 0 10rem; }
.pub-results__search {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  padding: 0 0.8rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  color: var(--ink-secondary);
}
.pub-results__search:focus-within {
  border-color: var(--pencil);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent);
}
.pub-results__search-input {
  width: 100%;
  min-width: 0;
  padding: 0.7rem 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 1rem;
}
.pub-results__search-input::placeholder { color: var(--ink-secondary); }
.pub-results__project-list {
  max-height: 22rem;
  margin-top: 0.7rem;
  overflow-y: auto;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  list-style: none;
}
.pub-results__project-list li + li { border-top: 1px solid var(--border); }
.pub-results__project-option {
  display: flex;
  width: 100%;
  min-height: 4rem;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.75rem 0.9rem;
  border: 0;
  background: transparent;
  color: var(--ink);
  text-align: left;
  cursor: pointer;
  transition: transform 0.16s ease;
}
.pub-results__project-option:hover,
.pub-results__project-option:focus-visible {
  outline: 0;
  background: color-mix(in srgb, var(--pencil) 8%, transparent);
  transform: translateX(2px);
}
.pub-results__project-option > span { min-width: 0; }
.pub-results__project-option strong,
.pub-results__project-option small { display: block; }
.pub-results__project-option strong { overflow-wrap: anywhere; font-size: 0.92rem; }
.pub-results__project-option small { margin-top: 0.2rem; color: var(--ink-secondary); font-size: 0.75rem; }
.pub-results__selected-project {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem 0;
  border-top: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
}
.pub-results__selected-project p,
.pub-results__selected-project span { color: var(--ink-secondary); font-size: 0.76rem; }
.pub-results__selected-project h2 { margin: 0.2rem 0; font-size: 1.2rem; overflow-wrap: anywhere; }
.pub-results__error { margin-top: 1rem; color: var(--danger); font-size: 0.86rem; }
.pub-results__filters {
  margin-top: 1.5rem;
  margin-bottom: 1.5rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
}
.pub-results__filter {
  font-family: inherit;
  font-size: 0.85rem;
  padding: 0.4rem 1rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 18%, transparent);
  border-radius: 999px;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 78%, transparent);
  cursor: pointer;
  transition: background 0.2s, color 0.2s, border-color 0.2s, transform 0.16s ease;
}
.pub-results__filter:hover {
  border-color: var(--pencil);
  color: var(--pencil);
  transform: translateY(-1px);
}
.pub-results__filter:active {
  transform: translateY(1px);
}
.pub-results__filter.is-active {
  background: var(--pencil);
  color: var(--on-accent);
  border-color: var(--pencil);
}
@media (max-width: 640px) {
  .pub-results__main { padding-right: 1.1rem; padding-left: 1.1rem; }
  .pub-results__views { display: grid; width: 100%; }
  .pub-results__view { min-width: 0; }
  .pub-results__selected-project { align-items: flex-start; flex-direction: column; }
  .pub-results__filters {
    margin-bottom: 1.1rem;
  }
}
</style>
