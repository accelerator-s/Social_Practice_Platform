<template>
  <div class="block-image block-component">
    <div
      class="spacer"
      :style="{ backgroundImage: 'url(' + data.url + ')' }"
    ></div>
    <img class="image" :src="data.url" :alt="data.alt || ''" />
  </div>
</template>

<script>
export default {
  name: "BlockImage",
  props: { data: { type: Object, default: () => ({}) } },
};
</script>

<style scoped>
.block-image {
  margin: 2.4rem 0;
}
.spacer {
  width: 100%;
  padding-top: 56%;
  background-size: cover;
  background-position: center;
  background-color: var(--placeholder);
}
.image {
  display: none;
}
</style>
