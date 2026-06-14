<template>
  <div :class="['text', 'block-component', data.layout]" v-html="data.text"></div>
</template>

<script>
export default {
  name: "BlockParagraph",
  props: { data: { type: Object, default: () => ({}) } },
};
</script>

<style scoped>
.block-component {
  margin: 1.6rem 0;
  line-height: 1.8;
}
.block-component >>> h3 {
  font-family: "ShipleyRegular", serif;
  font-size: 1.4rem;
  margin-bottom: 0.6rem;
  color: var(--pencil);
}
.block-component >>> p {
  margin-bottom: 0.8rem;
}
</style>
