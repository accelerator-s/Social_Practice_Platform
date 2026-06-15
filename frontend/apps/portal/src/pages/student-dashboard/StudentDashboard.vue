<!-- 学生控制面板（模拟）—— 登录学生的聚合视图：实践统计 + 推荐项目 + 最近通知。
     统计/用户读 mock 账户服务；推荐项目读项目 seed；通知读 mock seed。非真实登录态。 -->
<template>
  <div class="dash">
    <main class="dash__main">
      <HeadingSeparator caption="DASHBOARD · 学生面板" />
      <h1 class="dash__title">{{ greeting }}</h1>
      <p class="dash__note">这里是你的实践概览（模拟数据，非真实登录态）。</p>

      <BaseLoading v-if="loading" text="加载中…" />

      <template v-else>
        <BaseGrid class="dash__stats" min="10rem" gap="1rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="4px">
            <p class="dash__stat-num">{{ s.value }}</p>
            <p class="dash__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <section class="dash__section">
          <div class="dash__section-head">
            <h2 class="dash__section-title">推荐项目</h2>
            <router-link class="dash__more" :to="{ name: 'ProjectLibrary' }">
              查看全部
            </router-link>
          </div>
          <BaseGrid min="15rem" gap="1.4rem">
            <ProjectCard
              v-for="loc in recommended"
              :key="loc.id"
              :location="loc"
            />
          </BaseGrid>
        </section>

        <section class="dash__section">
          <div class="dash__section-head">
            <h2 class="dash__section-title">最近通知</h2>
            <router-link class="dash__more" :to="{ name: 'NotificationCenter' }">
              通知中心
            </router-link>
          </div>
          <BaseEmpty v-if="!notices.length" text="暂无通知" icon="alert" />
          <ul v-else class="dash__notices">
            <li v-for="n in notices" :key="n.id">
              <BaseCard pad="md" radius="3px" :class="{ 'is-unread': !n.read }">
                <div class="dash__notice-row">
                  <BaseTag variant="chip">{{ n.title }}</BaseTag>
                  <span class="dash__notice-date">{{ shortDate(n.date) }}</span>
                </div>
                <p class="dash__notice-body">{{ n.body }}</p>
              </BaseCard>
            </li>
          </ul>
        </section>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, fetchAccountStats, fetchNotifications } from "@shared/data/account.js";
import { fetchLocations } from "@shared/data/api.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ProjectCard from "../../components/projects/ProjectCard.vue";

export default {
  name: "StudentDashboard",
  components: {
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseTag,
    BaseEmpty,
    BaseLoading,
    ProjectCard,
  },
  data() {
    return { user: null, stats: null, locations: [], notices: [], loading: true };
  },
  computed: {
    greeting() {
      return this.user ? `你好，${this.user.name}` : "学生面板";
    },
    statItems() {
      if (!this.stats) return [];
      return [
        { label: "参与项目", value: this.stats.joinedProjects },
        { label: "已完成", value: this.stats.completedProjects },
        { label: "进行中", value: this.stats.ongoingProjects },
        { label: "已发布成果", value: this.stats.publishedResults },
      ];
    },
    recommended() {
      return this.locations.slice(0, 3);
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      const [user, stats, locations, notices] = await Promise.all([
        fetchCurrentUser(),
        fetchAccountStats(),
        fetchLocations(),
        fetchNotifications(),
      ]);
      this.user = user;
      this.stats = stats;
      this.locations = locations;
      this.notices = notices.slice(0, 3);
      this.loading = false;
    },
    shortDate(iso) {
      return String(iso).slice(0, 10);
    },
  },
};
</script>

<style scoped>
.dash {
  position: relative;
  min-height: 100%;
}
.dash__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
}
.dash__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.dash__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.dash__stats {
  margin-top: 2rem;
}
.dash__stat-num {
  font-family: "SabonLTStd", Georgia, serif;
  font-size: 2rem;
  font-weight: bold;
  font-variant-numeric: lining-nums tabular-nums;
  font-feature-settings: "lnum" 1, "tnum" 1;
  line-height: 1;
  letter-spacing: 0;
  color: var(--pencil);
}
.dash__stat-label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.2rem;
}
.dash__section {
  margin-top: 3rem;
}
.dash__section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1.2rem;
}
.dash__section-title {
  font-size: 1.3rem;
}
.dash__more {
  font-size: 0.82rem;
  opacity: 0.7;
}
.dash__more:hover {
  opacity: 1;
  color: var(--pencil);
}
.dash__notices {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.dash__notices .is-unread {
  border-color: var(--pencil);
}
.dash__notice-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.7rem;
}
.dash__notice-date {
  font-size: 0.78rem;
  opacity: 0.55;
}
.dash__notice-body {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.8;
  margin-top: 0.4rem;
}
</style>
