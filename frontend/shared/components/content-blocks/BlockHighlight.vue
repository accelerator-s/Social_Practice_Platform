<template>
  <div class="highlight" v-html="data.text"></div>
</template>

<script>
export default {
  name: "BlockHighlight",
  props: { data: { type: Object, default: () => ({}) } },
};
</script>

<style scoped>
/* 引述块：左侧绿边 + 浅绿底，替代旧衬线斜体居中样式。 */
.highlight {
  font-size: 1.1rem;
  line-height: 1.7;
  color: var(--pencil);
  margin: 2.4rem 0;
  padding: 1rem 1.2rem;
  border-left: 3px solid var(--pencil);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  background: var(--accent-soft);
}
</style>
