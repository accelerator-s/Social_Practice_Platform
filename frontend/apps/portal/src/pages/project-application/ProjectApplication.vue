<template>
  <div class="registration page" v-if="location">
    <router-link
      class="back"
      :to="{ name: 'ProjectDetail', params: { id: location.id } }"
      >{{ $t("ui.registration.back") }}</router-link
    >

    <header class="head">
      <HeadingSeparator :caption="location.name" />
      <h1 class="headline">{{ $t("ui.registration.header") }}</h1>
    </header>

    <BaseLoading v-if="loading" text="加载中…" />

    <BaseEmpty v-else-if="!activities.length" :text="$t('ui.registration.empty')" />

    <div class="layout" v-else-if="activities.length">
      <aside class="list">
        <button
          v-for="a in activities"
          :key="a.id"
          class="item"
          :class="{ active: a.id === selected }"
          @click="selected = a.id"
        >
          <span class="item-title">{{ a.title }}</span>
          <span class="item-date">{{ a.date }}</span>
        </button>
      </aside>

      <BaseCard v-if="current" as="section" class="detail">
        <h2 class="act-title">{{ current.title }}</h2>
        <dl class="facts">
          <div>
            <dt>{{ $t("ui.registration.date") }}</dt>
            <dd>{{ current.date }}</dd>
          </div>
          <div>
            <dt>{{ $t("ui.registration.place") }}</dt>
            <dd>{{ current.place }}</dd>
          </div>
          <div>
            <dt>{{ $t("ui.registration.capacity") }}</dt>
            <dd>{{ current.enrolled }} / {{ current.capacity }}</dd>
          </div>
        </dl>
        <p class="act-desc">{{ current.description }}</p>

        <ActivityForm :activity="current" />
      </BaseCard>
    </div>
  </div>
</template>

<script>
import { fetchLocation, fetchActivities } from "@shared/data/api.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ActivityForm from "../../components/activities/ActivityForm.vue";

export default {
  name: "ProjectApplication",
  components: { HeadingSeparator, BaseCard, BaseEmpty, BaseLoading, ActivityForm },
  data() {
    return { location: null, activities: [], selected: null, loading: true };
  },
  computed: {
    current() {
      return this.activities.find((a) => a.id === this.selected) || null;
    },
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
      [this.location, this.activities] = await Promise.all([
        fetchLocation(id),
        fetchActivities(id),
      ]);
      this.selected = this.activities.length ? this.activities[0].id : null;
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
.layout {
  max-width: 60rem;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 17rem 1fr;
  gap: 2rem;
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
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
  box-shadow: 0 0.7rem 1.8rem color-mix(in srgb, var(--shadow) 55%, transparent);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  cursor: pointer;
  transition: border-color 0.2s;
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
.detail {
  padding: 1.8rem 2rem;
}
.act-title {
  font-size: 1.4rem;
  margin-bottom: 1rem;
}
.facts {
  display: flex;
  flex-wrap: wrap;
  gap: 1.4rem;
  margin-bottom: 1.2rem;
}
.facts dt {
  font-size: 0.7rem;
  letter-spacing: 0.1em;
  opacity: 0.55;
}
.facts dd {
  font-size: 0.95rem;
  margin-top: 0.2rem;
}
.act-desc {
  font-size: 0.95rem;
  line-height: 1.7;
  opacity: 0.85;
  margin-bottom: 1.8rem;
}
@media (max-width: 40rem) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
