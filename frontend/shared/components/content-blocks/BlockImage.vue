<template>
  <div class="block-image block-component">
    <div class="spacer">
      <img class="image" :src="imageSrc" :alt="data.alt || ''" @error="onError" />
    </div>
  </div>
</template>

<script>
import { activityPlaceholderImage } from "../../data/media.js";
import { getTheme, onThemeChange } from "../../theme.js";

export default {
  name: "BlockImage",
  props: { data: { type: Object, default: () => ({}) } },
  data() {
    return { failed: false, theme: getTheme() };
  },
  mounted() {
    this._offTheme = onThemeChange((theme) => {
      this.theme = theme;
    });
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
  },
  computed: {
    imageSrc() {
      if (this.failed || !this.data.url) return activityPlaceholderImage(this.theme);
      return this.data.url;
    },
  },
  watch: {
    "data.url"() {
      this.failed = false;
    },
  },
  methods: {
    onError() {
      this.failed = true;
    },
  },
};
</script>

<style scoped>
.block-image {
  margin: 2.4rem 0;
}
.spacer {
  position: relative;
  width: 100%;
  padding-top: 56%;
  background-color: var(--placeholder);
  border-radius: var(--radius-sm);
  overflow: hidden;
}
.image {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}
</style>
