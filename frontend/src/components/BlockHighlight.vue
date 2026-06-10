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
.highlight {
  font-family: "ShipleyItalic", "ShipleyRegular", serif;
  font-style: italic;
  font-size: 1.6rem;
  line-height: 1.6;
  color: var(--pencil);
  text-align: center;
  margin: 3rem auto;
  max-width: 32rem;
}
</style>
