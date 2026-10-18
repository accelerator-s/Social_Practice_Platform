<template>
  <div class="outcome-groups">
    <section v-for="group in groups" :key="group.id" class="outcome-group">
      <header><h2>{{ group.category ? group.category.name : $t('outcome.uncategorized') }} <small>{{ group.items.length }}</small></h2>
      <p v-if="group.category && group.category.description">{{ group.category.description }}</p></header>
      <BaseGrid min="15rem" max-width="60rem"><ResultGalleryCard v-for="item in group.items" :key="item.id" :result="item" /></BaseGrid>
    </section>
  </div>
</template>
<script>
import BaseGrid from '@shared/components/ui/BaseGrid.vue';
import { groupOutcomes } from '@shared/data/outcome-media.js';
import ResultGalleryCard from './ResultGalleryCard.vue';
export default { name: 'OutcomeGroups', components: { BaseGrid, ResultGalleryCard }, props: { items: { type: Array, default: () => [] } }, computed: { groups() { return groupOutcomes(this.items); } } };
</script>
<style scoped>
.outcome-groups { max-width: 60rem; margin: 0 auto; }
.outcome-group { margin: 1.5rem 0 2.5rem; }
.outcome-group header { margin-bottom: 1rem; border-bottom: 1px solid var(--border); padding-bottom: .8rem; }
.outcome-group h2 { font-size: 1.2rem; }
.outcome-group small { font-size: .8rem; color: var(--ink-secondary); margin-left: .5rem; }
.outcome-group p { white-space: pre-wrap; color: var(--ink-secondary); line-height: 1.7; margin-top: .5rem; }
</style>
