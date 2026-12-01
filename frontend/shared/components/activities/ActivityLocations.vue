<template>
  <div class="activity-locations">
    <p v-if="activity.place">{{ activity.place }}</p>
    <ul v-else-if="places.length" :aria-label="$t('common.activityLocations.bound')">
      <li v-for="place in places" :key="place.seq">{{ place.label }}</li>
    </ul>
    <p v-else>{{ $t('common.location.unset') }}</p>
  </div>
</template>
<script>
export default {
  name: "ActivityLocations",
  props: {
    activity: { type: Object, required: true },
    project: { type: Object, required: true },
  },
  computed: {
    places() {
      const locations = this.project.locations || [];
      return [...new Set(this.activity.locationSeqs || [])]
        .filter((seq) => Number.isInteger(seq) && locations[seq])
        .map((seq) => ({ seq, label: [...new Set([
          locations[seq].province, locations[seq].city, locations[seq].address,
        ].filter(Boolean))].join(" · ") }));
    },
  },
};
</script>
<style scoped>
.activity-locations { min-width: 0; }
.activity-locations ul { display: grid; gap: 0.5rem; list-style: none; }
.activity-locations li { overflow-wrap: anywhere; }
.activity-locations__note { margin-top: 0.5rem; color: var(--ink-secondary); }
</style>
