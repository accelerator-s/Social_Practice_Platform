<template>
  <div class="account">
    <main class="account__main">
      <HeadingSeparator :caption="$t('portal.accountCenter.caption')" />
      <h1 class="account__title">{{ $t("portal.accountCenter.title") }}</h1>

      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <template v-else-if="user">
        <BaseCard as="section" class="account__profile" pad="lg" radius="8px">
          <div class="account__avatar" :style="{ background: user.avatarColor }">
            {{ user.name.slice(0, 1) }}
          </div>
          <div class="account__id">
            <div class="account__name-row">
              <h2 class="account__name">{{ user.name }}</h2>
              <BaseTag :variant="user.emailVerified ? 'solid' : 'chip'">
                {{ user.emailVerified ? $t("portal.accountCenter.emailVerified") : $t("portal.accountCenter.emailPending") }}
              </BaseTag>
            </div>
            <p class="account__meta">{{ user.college }} · {{ user.grade }}</p>
            <p class="account__bio">{{ user.bio }}</p>
          </div>
          <dl class="account__fields">
            <div><dt>{{ $t("portal.accountCenter.studentId") }}</dt><dd>{{ user.studentId }}</dd></div>
            <div><dt>{{ $t("portal.accountCenter.email") }}</dt><dd>{{ user.email }}</dd></div>
            <div><dt>{{ $t("portal.accountCenter.phone") }}</dt><dd>{{ user.phone }}</dd></div>
            <div><dt>{{ $t("portal.accountCenter.joinedAt") }}</dt><dd>{{ user.joinedAt }}</dd></div>
          </dl>
        </BaseCard>

        <BaseGrid v-if="stats" class="account__stats" min="11rem" gap="1.2rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="4px">
            <p class="account__stat-num">{{ s.value }}</p>
            <p class="account__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <div class="account__links">
          <BaseButton variant="outline" @click="$router.push($loc({ name: $routes.portal.notifications }))">
            {{ $t("portal.accountCenter.notifications") }}
          </BaseButton>
          <BaseButton variant="outline" @click="$router.push($loc({ name: $routes.portal.projects.list }))">
            {{ $t("portal.accountCenter.browseProjects") }}
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, fetchAccountStats } from "@shared/data/account.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "AccountCenter",
  components: {
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseTag,
    BaseButton,
    BaseLoading,
  },
  data() {
    return { user: null, stats: null, loading: true };
  },
  computed: {
    statItems() {
      if (!this.stats) return [];
      return [
        { label: this.$t("portal.accountCenter.statJoined"), value: this.stats.joinedProjects },
        { label: this.$t("portal.accountCenter.statCompleted"), value: this.stats.completedProjects },
        { label: this.$t("portal.accountCenter.statOngoing"), value: this.stats.ongoingProjects },
        { label: this.$t("portal.accountCenter.statPublished"), value: this.stats.publishedResults },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      [this.user, this.stats] = await Promise.all([
        fetchCurrentUser(),
        fetchAccountStats(),
      ]);
      this.loading = false;
    },
  },
};
</script>

<style scoped>
.account {
  position: relative;
  min-height: 100%;
}
.account__main {
  position: relative;
  z-index: 1;
  max-width: 56rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
}
.account__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.account__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.account__profile {
  margin-top: 2.4rem;
  display: grid;
  grid-template-columns: auto 1fr;
  grid-template-areas: "avatar id" "fields fields";
  gap: 1.4rem 1.6rem;
}
.account__avatar {
  grid-area: avatar;
  width: 4.6rem;
  height: 4.6rem;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: "ShipleyRegular", serif;
  font-size: 2rem;
  color: var(--on-accent);
}
.account__id {
  grid-area: id;
}
.account__name-row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.account__name {
  font-size: 1.5rem;
}
.account__meta {
  margin-top: 0.4rem;
  font-size: 0.88rem;
  opacity: 0.7;
}
.account__bio {
  margin-top: 0.6rem;
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
}
.account__fields {
  grid-area: fields;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(11rem, 1fr));
  gap: 1rem;
  padding-top: 1.2rem;
  border-top: 1px solid var(--border);
}
.account__fields dt {
  font-size: 0.7rem;
  letter-spacing: 0.1em;
  opacity: 0.55;
}
.account__fields dd {
  font-size: 0.95rem;
  margin-top: 0.2rem;
}
.account__stats {
  margin-top: 1.6rem;
}
.account__stat-num {
  font-family: "ShipleyRegular", serif;
  font-size: 1.8rem;
  color: var(--pencil);
}
.account__stat-label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.2rem;
}
.account__links {
  margin-top: 2rem;
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
}
@media (max-width: 36rem) {
  .account__profile {
    grid-template-columns: 1fr;
    grid-template-areas: "avatar" "id" "fields";
    justify-items: start;
  }
}
</style>
