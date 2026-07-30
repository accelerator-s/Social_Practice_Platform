<!-- 站内成果详情：单条成果展示页，含封面、类型、日期、查看原始资源与回到所属项目。 -->
<template>
  <div class="result-page">
    <main class="result-page__main">
      <BaseBackLink class="result-page__back" :to="$loc({ name: $routes.portal.results.list })">
        {{ $t("portal.publicResultDetail.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!result" :text="$t('portal.publicResultDetail.notFound')" icon="alert" />

      <template v-else>
        <HeadingSeparator :caption="typeLabel" />
        <h1 class="result-page__title">{{ result.title }}</h1>
        <p class="result-page__date">{{ $t("portal.publicResultDetail.publishedAt", { date: result.date }) }}</p>

        <BaseCard as="section" class="result-page__media" radius="8px">
          <div v-if="result.type === 'image'" class="result-page__image">
            <img :src="result.url" :alt="result.title" />
          </div>
          <video
            v-else-if="result.type === 'video'"
            class="result-page__video"
            :src="result.url"
            :poster="result.thumbnail || undefined"
            controls
            preload="metadata"
          ></video>
          <div v-else class="result-page__thumb">
            <img :src="thumbImage" :alt="$t('portal.publicResultDetail.coverAlt', { title: result.title })" @error="onThumbError" />
          </div>
        </BaseCard>

        <section v-if="result.description" class="result-page__description">
          <h2>{{ $t("portal.publicResultDetail.description") }}</h2>
          <p>{{ result.description }}</p>
        </section>

        <p v-if="result.originalFileName" class="result-page__file">
          {{ result.originalFileName }}
          <template v-if="result.fileSize"> · {{ formatSize(result.fileSize) }}</template>
        </p>

        <div class="result-page__actions">
          <a class="result-page__src" :href="result.url" target="_blank" rel="noopener">
            <BaseButton variant="solid">{{ $t("portal.publicResultDetail.viewSource") }}</BaseButton>
          </a>
          <BaseButton
            v-if="location"
            variant="outline"
            @click="$router.push($loc({ name: $routes.portal.projects.detail, params: { projectId: location.id } }))"
          >
            {{ $t("portal.publicResultDetail.goToProject", { name: location.name }) }}
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchResult, fetchLocation } from "@shared/data/api.js";
import { activityPlaceholderImage } from "@shared/data/media.js";
import { getTheme, onThemeChange } from "@shared/theme.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const TYPE_KEYS = {
  image: "portal.publicResultDetail.typeImage",
  video: "portal.publicResultDetail.typeVideo",
  article: "portal.publicResultDetail.typeArticle",
};

export default {
  name: "PublicResultDetail",
  components: {
    HeadingSeparator,
    BaseBackLink,
    BaseCard,
    BaseButton,
    BaseEmpty,
    BaseLoading,
  },
  data() {
    return { result: null, location: null, loading: true, thumbFailed: false, theme: getTheme() };
  },
  computed: {
    typeLabel() {
      if (!this.result) return "";
      const key = TYPE_KEYS[this.result.type];
      return key ? this.$t(key) : this.$t("portal.publicResultDetail.typeDefault");
    },
    thumbImage() {
      if (this.thumbFailed || !this.result || !this.result.thumbnail) {
        return activityPlaceholderImage(this.theme);
      }
      return this.result.thumbnail;
    },
  },
  watch: {
    "$route.params.resultId": "load",
  },
  created() {
    this.load();
  },
  mounted() {
    this._offTheme = onThemeChange((theme) => {
      this.theme = theme;
    });
  },
  beforeDestroy() {
    if (this._offTheme) this._offTheme();
  },
  methods: {
    async load() {
      this.loading = true;
      this.location = null;
      this.thumbFailed = false;
      this.result = await fetchResult(this.$route.params.resultId);
      if (this.result && this.result.locationId) {
        this.location = await fetchLocation(this.result.locationId);
      }
      this.loading = false;
    },
    onThumbError() {
      this.thumbFailed = true;
    },
    formatSize(bytes) {
      if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
      return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
    },
  },
};
</script>

<style scoped>
.result-page {
  position: relative;
  min-height: 100%;
}
.result-page__main {
  position: relative;
  z-index: 1;
  max-width: 48rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
}
.result-page__back {
  margin-bottom: 2rem;
}
.result-page__title {
  font-weight: 700;
  font-size: clamp(1.8rem, 4vw, 2.6rem);
  margin-top: 0.6rem;
}
.result-page__date {
  margin-top: 0.4rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.result-page__media {
  margin-top: 1.8rem;
}
.result-page__thumb {
  position: relative;
  padding-top: 56%;
  background-color: var(--placeholder);
  overflow: hidden;
}
.result-page__image {
  display: flex;
  min-height: 16rem;
  max-height: 38rem;
  align-items: center;
  justify-content: center;
  background: var(--placeholder);
}
.result-page__image img {
  width: 100%;
  max-height: 38rem;
  display: block;
  object-fit: contain;
}
.result-page__video {
  width: 100%;
  max-height: 38rem;
  display: block;
  background: #111;
}
.result-page__thumb img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}
.result-page__actions {
  margin-top: 1.8rem;
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
}
.result-page__description {
  margin-top: 1.8rem;
  padding-top: 1.4rem;
  border-top: 1px solid var(--border);
}
.result-page__description h2 { font-size: 1.05rem; }
.result-page__description p { margin-top: 0.65rem; line-height: 1.75; white-space: pre-wrap; }
.result-page__file { margin-top: 1rem; font-size: 0.78rem; color: var(--ink-secondary); overflow-wrap: anywhere; }
.result-page__src {
  display: inline-flex;
}
</style>
