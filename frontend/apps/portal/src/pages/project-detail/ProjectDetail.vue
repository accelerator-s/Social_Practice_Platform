<template>
  <div class="detail page" v-if="location">
    <router-link class="back" :to="$loc({ name: $routes.portal.home, query: { map: '1' } })">{{
      $t("ui.detail.back") }}</router-link>

    <header class="head">
      <p class="province">{{ location.province }}</p>
      <h1 class="name">{{ location.name }}</h1>
      <p class="summary">{{ location.summary }}</p>
    </header>

    <article class="content">
      <!-- 动态 block 渲染：block-paragraph/-column/-image/-highlight。 -->
      <component
        v-for="(block, i) in location.content"
        :is="block.type"
        :key="i"
        :data="block"
      />
    </article>

    <nav class="cta-row">
      <router-link
        class="cta"
        v-if="location.hasResults"
        :to="$loc({ name: $routes.portal.projects.results, params: { projectId: location.id } })"
        >{{ $t("ui.detail.results") }}</router-link
      >
      <router-link
        class="cta primary"
        v-if="location.hasRegistration"
        :to="$loc({ name: $routes.portal.projects.apply, params: { projectId: location.id } })"
        >{{ $t("ui.detail.registration") }}</router-link
      >
    </nav>

    <section v-if="location.memberRecruitmentEnabled" class="membership">
      <h2>{{ $t("portal.projectMembership.title") }}</h2>
      <textarea
        v-model.trim="membershipNote"
        :placeholder="$t('portal.projectMembership.notePlaceholder')"
        maxlength="500"
      />
      <BaseButton
        variant="solid"
        :disabled="membershipSubmitting || membershipApplied"
        @click="applyMembership"
      >
        {{
          membershipApplied
            ? $t("portal.projectMembership.applied")
            : $t("portal.projectMembership.apply")
        }}
      </BaseButton>
      <p v-if="membershipError" class="membership__error">{{ membershipError }}</p>
    </section>
  </div>
</template>

<script>
import { fetchLocation } from "@shared/data/api.js";
import { applyProjectMembership } from "@shared/data/my-projects.js";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BlockParagraph from "@shared/components/content-blocks/BlockParagraph.vue";
import BlockColumn from "@shared/components/content-blocks/BlockColumn.vue";
import BlockImage from "@shared/components/content-blocks/BlockImage.vue";
import BlockHighlight from "@shared/components/content-blocks/BlockHighlight.vue";

export default {
  name: "ProjectDetail",
  // 组件名与 block.type 字符串一致，供 <component :is> 动态匹配。
  components: {
    "block-paragraph": BlockParagraph,
    "block-column": BlockColumn,
    "block-image": BlockImage,
    "block-highlight": BlockHighlight,
    BaseButton,
  },
  data() {
    return {
      location: null,
      membershipNote: "",
      membershipSubmitting: false,
      membershipApplied: false,
      membershipError: "",
    };
  },
  watch: {
    "$route.params.projectId": "load",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.location = await fetchLocation(this.$route.params.projectId);
      this.membershipApplied = false;
      this.membershipError = "";
    },
    async applyMembership() {
      this.membershipSubmitting = true;
      this.membershipError = "";
      try {
        await applyProjectMembership(this.location.id, this.membershipNote);
        this.membershipApplied = true;
      } catch (e) {
        this.membershipError = e.message;
      } finally {
        this.membershipSubmitting = false;
      }
    },
  },
};
</script>

<style scoped>
.page {
  min-height: 100%;
  padding: 6rem 2rem 5rem;
}
.back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 2rem;
}
.back:hover {
  opacity: 1;
  color: var(--pencil);
}
.head {
  max-width: 60rem;
  margin: 0 auto 2.4rem;
  text-align: center;
}
.province {
  font-size: 0.85rem;
  letter-spacing: 0.2em;
  opacity: 0.6;
}
.name {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2.4rem, 5vw, 3.6rem);
  margin: 0.4rem 0 0.8rem;
}
.summary {
  font-size: 1rem;
  opacity: 0.85;
  line-height: 1.7;
}
.content {
  max-width: 60rem;
  margin: 0 auto;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  padding: 2.4rem 3rem;
  border: 1px solid var(--border);
  border-radius: 4px;
  box-shadow: 0 1.1rem 3rem var(--shadow);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
}
.cta-row {
  max-width: 60rem;
  margin: 2.4rem auto 0;
  display: flex;
  gap: 1rem;
  justify-content: center;
  flex-wrap: wrap;
}
.cta {
  padding: 0.7rem 1.6rem;
  border: 1px solid var(--pencil);
  color: var(--pencil);
  border-radius: 3px;
  letter-spacing: 0.1em;
  font-size: 0.9rem;
  transition: background 0.2s, color 0.2s;
}
.cta:hover,
.cta.primary {
  background: var(--pencil);
  color: var(--on-accent);
}
.cta.primary:hover {
  opacity: 0.9;
}

@media (max-width: 48rem) {
  .content {
    padding: 1.5rem 1.2rem;
  }
}
.membership {
  max-width: 42rem;
  margin: 2.5rem auto 0;
  padding-top: 1.5rem;
  border-top: 1px solid var(--border);
}
.membership h2 {
  font-size: 1.1rem;
  margin-bottom: 0.7rem;
}
.membership textarea {
  display: block;
  width: 100%;
  min-height: 6rem;
  resize: vertical;
  margin-bottom: 0.8rem;
  padding: 0.7rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--ink);
  font: inherit;
}
.membership__error {
  margin-top: 0.6rem;
  color: var(--danger);
  font-size: 0.85rem;
}</style>
