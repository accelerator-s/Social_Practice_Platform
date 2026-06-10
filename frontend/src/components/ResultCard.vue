<template>
  <a class="result-card" :href="result.url" target="_blank" rel="noopener">
    <div class="thumb" :style="thumbStyle">
      <span class="type">{{ typeLabel }}</span>
    </div>
    <div class="meta">
      <h4 class="title">{{ result.title }}</h4>
      <time class="date">{{ result.date }}</time>
    </div>
  </a>
</template>

<script>
// 成果库卡片。type: image|video|article。
const TYPE_LABELS = { image: "图片", video: "视频", article: "文章" };

export default {
  name: "ResultCard",
  props: { result: { type: Object, required: true } },
  computed: {
    typeLabel() {
      return TYPE_LABELS[this.result.type] || "成果";
    },
    thumbStyle() {
      return this.result.thumbnail
        ? { backgroundImage: `url(${this.result.thumbnail})` }
        : {};
    },
  },
};
</script>

<style scoped>
.result-card {
  display: flex;
  flex-direction: column;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 4px;
  overflow: hidden;
  box-shadow: 0 1rem 2.4rem color-mix(in srgb, var(--shadow) 70%, transparent);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  transition: transform 0.2s;
}
.result-card:hover {
  transform: translateY(-3px);
}
.thumb {
  position: relative;
  padding-top: 66%;
  background-color: var(--placeholder);
  background-size: cover;
  background-position: center;
}
.type {
  position: absolute;
  top: 0.6rem;
  left: 0.6rem;
  font-size: 0.7rem;
  letter-spacing: 0.1em;
  background: rgba(43, 43, 43, 0.8);
  color: #fff; /* 标签底为半透明深色，文字恒白 */
  padding: 0.15rem 0.5rem;
  border-radius: 2px;
}
.meta {
  padding: 0.9rem;
}
.title {
  font-size: 1rem;
  margin-bottom: 0.3rem;
}
.date {
  font-size: 0.75rem;
  opacity: 0.55;
}
</style>
