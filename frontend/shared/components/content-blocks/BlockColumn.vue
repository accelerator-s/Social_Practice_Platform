<template>
  <div class="block-component block-column">
    <div class="text title" v-html="data.heading" v-if="data.heading"></div>
    <div class="text column" v-html="data.text" v-if="data.text"></div>
  </div>
</template>

<script>
export default {
  name: "BlockColumn",
  props: { data: { type: Object, default: () => ({}) } },
};
</script>

<style scoped>
.block-column {
  margin: 1.6rem 0;
}
.title >>> h3 {
  font-family: "ShipleyRegular", serif;
  font-size: 1.4rem;
  color: var(--pencil);
  margin-bottom: 0.6rem;
}
.column {
  line-height: 1.8;
}
.column >>> p {
  margin-bottom: 0.8rem;
}
</style>
