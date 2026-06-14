<!-- 用户中心（模拟）—— 个人资料 + 实践统计 + 入口。数据来自 mock 账户服务。
     fetchCurrentUser / fetchAccountStats 读本地 seed，非真实登录态。 -->
<template>
  <div class="account">
    <PaperBackdrop />
    <main class="account__main">
      <HeadingSeparator caption="ACCOUNT · 用户中心" />
      <h1 class="account__title">用户中心</h1>
      <p class="account__note">以下资料与统计均为模拟数据（读本地 seed），非真实账户。</p>

      <BaseLoading v-if="loading" text="加载中…" />

      <template v-else-if="user">
        <BaseCard as="section" class="account__profile" pad="lg" radius="8px">
          <div class="account__avatar" :style="{ background: user.avatarColor }">
            {{ user.name.slice(0, 1) }}
          </div>
          <div class="account__id">
            <div class="account__name-row">
              <h2 class="account__name">{{ user.name }}</h2>
              <BaseTag :variant="user.emailVerified ? 'solid' : 'chip'">
                {{ user.emailVerified ? "邮箱已验证" : "待验证" }}
              </BaseTag>
            </div>
            <p class="account__meta">{{ user.college }} · {{ user.grade }}</p>
            <p class="account__bio">{{ user.bio }}</p>
          </div>
          <dl class="account__fields">
            <div><dt>学号</dt><dd>{{ user.studentId }}</dd></div>
            <div><dt>邮箱</dt><dd>{{ user.email }}</dd></div>
            <div><dt>手机</dt><dd>{{ user.phone }}</dd></div>
            <div><dt>加入时间</dt><dd>{{ user.joinedAt }}</dd></div>
          </dl>
        </BaseCard>

        <BaseGrid v-if="stats" class="account__stats" min="11rem" gap="1.2rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="4px">
            <p class="account__stat-num">{{ s.value }}</p>
            <p class="account__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <div class="account__links">
          <BaseButton variant="outline" @click="$router.push({ name: 'NotificationCenter' })">
            通知中心
          </BaseButton>
          <BaseButton variant="outline" @click="$router.push({ name: 'ProjectLibrary' })">
            浏览项目库
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, fetchAccountStats } from "@shared/data/account.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "AccountCenter",
  components: {
    PaperBackdrop,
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
        { label: "参与项目", value: this.stats.joinedProjects },
        { label: "已完成", value: this.stats.completedProjects },
        { label: "进行中", value: this.stats.ongoingProjects },
        { label: "已发布成果", value: this.stats.publishedResults },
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
