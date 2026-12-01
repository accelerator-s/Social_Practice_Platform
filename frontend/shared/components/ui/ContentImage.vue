<template>
  <div class="content-image">
    <img v-if="current" :key="current" :src="current" :alt="alt" @error="fail" />
    <span v-else class="content-image__empty" role="img" :aria-label="alt + '：' + message">{{ message }}</span>
  </div>
</template>

<script>
export default {
  name: "ContentImage",
  props: {
    src: { type: String, default: "" },
    alt: { type: String, default: "" },
  },
  data() { return { failed: false }; },
  computed: {
    imageUrl() { return typeof this.src === "string" ? this.src.trim() : ""; },
    current() { return this.failed ? "" : this.imageUrl; },
    message() { return this.$t(this.imageUrl ? "common.media.failed" : "common.media.empty"); },
  },
  watch: { src() { this.failed = false; } },
  methods: {
    fail(event) {
      // 只记录触发错误的图片，避免旧请求影响刚换上的封面。
      const src = event.target.getAttribute("src");
      if (src === this.imageUrl) this.failed = true;
    },
  },
};
</script>

<style scoped>
.content-image { position: relative; overflow: hidden; background: var(--placeholder); }
.content-image img { display: block; width: 100%; height: 100%; object-fit: cover; }
.content-image__empty { display: flex; align-items: center; justify-content: center; min-height: 5rem; height: 100%; padding: 1rem; color: var(--ink-secondary); font-size: 0.8rem; text-align: center; }
</style>
