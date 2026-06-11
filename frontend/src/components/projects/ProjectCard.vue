<template>
  <router-link
    class="project-card"
    :to="{ name: 'ProjectDetail', params: { id: location.id } }"
  >
    <div
      class="cover"
      :class="{ 'is-placeholder': isDefaultCover }"
      :style="coverStyle"
    >
      <img :src="coverImage" :alt="`${location.name}项目图片`" @error="onCoverError" />
      <span class="category" :style="{ color: location.pencilColor }">{{
        categoryLabel
      }}</span>
    </div>
    <div class="body">
      <h3 class="name">{{ location.name }}</h3>
      <p class="province">{{ location.province }}</p>
      <p class="summary">{{ location.summary }}</p>
    </div>
  </router-link>
</template>

<script>
// 项目库卡片。点击进入项目详情。
import {
  activityPlaceholderImage,
  activityImageCandidates,
  isActivityPlaceholder,
} from "../../data/media.js";
import { getTheme, onThemeChange } from "../../theme.js";

const CATEGORY_LABELS = ["红色教育", "乡村支教", "生态环保"];

export default {
  name: "ProjectCard",
  props: {
    location: { type: Object, required: true },
    activity: { type: Object, default: null },
  },
  data() {
    return {
      coverFailed: false,
      theme: getTheme(),
    };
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
    categoryLabel() {
      return CATEGORY_LABELS[this.location.category] || "实践项目";
    },
    coverImage() {
      const fallback = activityPlaceholderImage(this.theme);
      if (this.coverFailed) return fallback;
      return activityImageCandidates(this.activity, this.theme)[0] || fallback;
    },
    isDefaultCover() {
      return isActivityPlaceholder(this.coverImage);
    },
    coverStyle() {
      const s = {};
      if (this.location.pencilColor)
        s.borderColor = this.location.pencilColor;
      return s;
    },
  },
  watch: {
    "activity.id"() {
      this.coverFailed = false;
    },
    "location.id"() {
      this.coverFailed = false;
    },
  },
  methods: {
    onCoverError() {
      if (!isActivityPlaceholder(this.coverImage)) {
        this.coverFailed = true;
      }
    },
  },
};
</script>

<style scoped>
.project-card {
  display: flex;
  flex-direction: column;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 4px;
  overflow: hidden;
  box-shadow: 0 1rem 2.4rem color-mix(in srgb, var(--shadow) 70%, transparent);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  transition: transform 0.25s, box-shadow 0.25s;
}
.project-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 10px 30px var(--shadow);
}
.cover {
  position: relative;
  padding-top: 58%;
  background-color: var(--placeholder);
  border-bottom: 2px solid var(--pencil);
  overflow: hidden;
}
.cover img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}
.cover.is-placeholder img {
  object-fit: cover;
}
.category {
  position: absolute;
  z-index: 1;
  left: 0.8rem;
  bottom: 0.8rem;
  font-size: 0.75rem;
  letter-spacing: 0;
  background: var(--surface);
  padding: 0.2rem 0.6rem;
  border-radius: 2px;
}
.body {
  padding: 1.2rem;
}
.name {
  font-family: "ShipleyRegular", serif;
  font-size: 1.4rem;
  margin-bottom: 0.2rem;
}
.province {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-bottom: 0.6rem;
}
.summary {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
}
</style>
