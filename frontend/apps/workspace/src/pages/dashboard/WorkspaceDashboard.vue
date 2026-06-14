<!-- 工作台首页（模拟）—— 我的项目 + 统计 + 待处理概览。
     项目读本地 seed；viewerRole（owner/member/viewer）是模拟字段，不是真实权限。 -->
<template>
  <div class="ws-dash">
    <PaperBackdrop />
    <WorkspaceHeader />
    <main class="ws-dash__main">
      <HeadingSeparator caption="WORKSPACE · 项目工作台" />
      <h1 class="ws-dash__title">我的项目</h1>
      <p class="ws-dash__note">
        以下项目与统计均为模拟数据，负责人 / 队员 / 访客身份用于演示，非真实权限。
      </p>

      <BaseLoading v-if="loading" text="加载中…" />

      <template v-else>
        <BaseGrid class="ws-dash__stats" min="11rem" gap="1rem">
          <BaseCard v-for="s in statItems" :key="s.label" pad="md" radius="4px">
            <p class="ws-dash__stat-num">{{ s.value }}</p>
            <p class="ws-dash__stat-label">{{ s.label }}</p>
          </BaseCard>
        </BaseGrid>

        <BaseEmpty v-if="!projects.length" text="你还没有参与任何项目" icon="alert" />

        <ul v-else class="ws-dash__list">
          <li v-for="p in projects" :key="p.id">
            <BaseCard pad="md" radius="4px" interactive @click.native="open(p)">
              <div class="ws-dash__row">
                <h2 class="ws-dash__name">{{ p.name }}</h2>
                <StatusTag :status="p.viewerRole" />
                <StatusTag :status="p.status" />
              </div>
              <p class="ws-dash__province">{{ p.province }}</p>
              <p class="ws-dash__summary">{{ p.summary }}</p>
              <div class="ws-dash__meta">
                <span>{{ p.members.length }} 名成员</span>
                <span v-if="p.applications.length">{{ p.applications.length }} 份待处理申请</span>
                <span>{{ p.outcomes.length }} 项成果</span>
              </div>
            </BaseCard>
          </li>
        </ul>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchMyProjects, fetchWorkspaceStats } from "@shared/data/workspace.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseGrid from "@shared/components/ui/BaseGrid.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import WorkspaceHeader from "../../components/shell/WorkspaceHeader.vue";
import StatusTag from "../../components/shell/StatusTag.vue";

export default {
  name: "WorkspaceDashboard",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseCard,
    BaseGrid,
    BaseEmpty,
    BaseLoading,
    WorkspaceHeader,
    StatusTag,
  },
  data() {
    return { projects: [], stats: null, loading: true };
  },
  computed: {
    statItems() {
      if (!this.stats) return [];
      return [
        { label: "参与项目", value: this.stats.projectCount },
        { label: "进行中", value: this.stats.ongoingCount },
        { label: "待处理申请", value: this.stats.pendingApplications },
        { label: "待审核成果", value: this.stats.pendingOutcomes },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      [this.projects, this.stats] = await Promise.all([
        fetchMyProjects(),
        fetchWorkspaceStats(),
      ]);
      this.loading = false;
    },
    open(p) {
      this.$router.push({ name: "ProjectManage", params: { id: p.id } });
    },
  },
};
</script>

<style scoped>
.ws-dash {
  position: relative;
  min-height: 100%;
}
.ws-dash__main {
  position: relative;
  z-index: 1;
  max-width: 56rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.ws-dash__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.8rem, 4vw, 2.8rem);
  margin-top: 0.6rem;
}
.ws-dash__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.ws-dash__stats {
  margin-top: 1.8rem;
}
.ws-dash__stat-num {
  font-family: "ShipleyRegular", serif;
  font-size: 1.8rem;
  color: var(--pencil);
}
.ws-dash__stat-label {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-top: 0.2rem;
}
.ws-dash__list {
  margin-top: 2rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
  list-style: none;
}
.ws-dash__row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
}
.ws-dash__name {
  font-size: 1.2rem;
}
.ws-dash__province {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.3rem;
}
.ws-dash__summary {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
  margin-top: 0.5rem;
}
.ws-dash__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  margin-top: 0.8rem;
  font-size: 0.8rem;
  opacity: 0.65;
}
</style>
