<template>
  <BaseCard
    as="router-link"
    interactive
    class="project-card"
    :to="$loc({ name: $routes.portal.projects.detail, params: { projectId: location.id } })"
  >
    <div
      class="cover"
      :class="{ 'is-placeholder': isDefaultCover }"
      :style="coverStyle"
    >
      <img :src="coverImage" :alt="$t('portal.projectCard.imageAlt', { name: location.name })" @error="onCoverError" />
      <BaseTag variant="surface" class="category" :color="categoryColor">{{
        categoryLabel
      }}</BaseTag>
    </div>
    <div class="body">
      <h3 class="name">{{ location.name }}</h3>
      <p class="province">{{ locationLine }}</p>
      <p class="summary">{{ location.summary }}</p>
    </div>
  </BaseCard>
</template>

<script>
// 项目库卡片。点击进入项目详情。
import {
  activityPlaceholderImage,
  activityImageCandidates,
  isActivityPlaceholder,
} from "@shared/data/media.js";
import { getTheme, onThemeChange } from "@shared/theme.js";
import { locationLineLabel } from "@shared/data/schema.js";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";

const CATEGORY_KEYS = [
  "portal.projectCard.categoryRed",
  "portal.projectCard.categoryTeaching",
  "portal.projectCard.categoryEco",
  "portal.projectCard.categoryTechnology",
  "portal.projectCard.categoryCulture",
  "portal.projectCard.categoryCommunity",
  "portal.projectCard.categoryHealth",
  "portal.projectCard.categoryLegal",
  "portal.projectCard.categoryLabor",
];
const CATEGORY_COLORS = ["#A84A4A", "#B8956C", "#2F5942"];

export default {
  name: "ProjectCard",
  components: { BaseCard, BaseTag },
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
    locationLine() {
      return locationLineLabel(this.location.locations, (key, params) => this.$t(key, params));
    },
    categoryLabel() {
      if (this.location.categoryName) return this.location.categoryName;
      const key = CATEGORY_KEYS[this.location.category];
      return key ? this.$t(key) : this.$t("portal.projectCard.categoryDefault");
    },
    categoryColor() {
      return CATEGORY_COLORS[this.location.category] || this.location.pencilColor || "";
    },
    coverImage() {
      const placeholder = activityPlaceholderImage(this.theme);
      if (this.coverFailed) return placeholder;
      return activityImageCandidates(this.activity, this.theme)[0] || placeholder;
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
}
.body {
  padding: 1.2rem;
}
.name {
  font-weight: 700;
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
