<!-- 项目管理（模拟）—— 行程 / 招募 / 成员 / 成果 多标签。写操作仅改内存，刷新还原。
     viewerRole（owner/member/viewer）是模拟字段，canManage 由它决定，不是真实权限。 -->
<template>
  <div class="manage">
    <PaperBackdrop />
    <WorkspaceHeader />
    <main class="manage__main">
      <router-link class="manage__back" :to="{ name: 'WorkspaceDashboard' }">
        返回工作台
      </router-link>

      <BaseLoading v-if="loading" text="加载中…" />

      <BaseEmpty v-else-if="!project" text="未找到该项目" icon="alert" />

      <template v-else>
        <div class="manage__head">
          <HeadingSeparator :caption="project.province" />
          <div class="manage__title-row">
            <h1 class="manage__title">{{ project.name }}</h1>
            <StatusTag :status="project.viewerRole" />
            <StatusTag :status="project.status" />
          </div>
          <p class="manage__summary">{{ project.summary }}</p>
          <div class="manage__top-actions">
            <BaseButton
              v-if="canManage"
              variant="outline"
              size="sm"
              @click="$router.push({ name: 'ProjectEdit', params: { id: project.id } })"
            >
              编辑项目
            </BaseButton>
            <span v-else class="manage__readonly">访客视图：仅可浏览，不能编辑（模拟权限）。</span>
          </div>
        </div>

        <nav class="manage__tabs" role="tablist">
          <button
            v-for="t in tabs"
            :key="t.value"
            type="button"
            class="manage__tab"
            :class="{ 'is-active': t.value === tab }"
            @click="tab = t.value"
          >
            {{ t.label }}
          </button>
        </nav>

        <section class="manage__panel">
          <SchedulePanel v-if="tab === 'schedule'" :schedule="project.schedule" />
          <RecruitmentPanel
            v-else-if="tab === 'recruitment'"
            :applications="project.applications"
            :can-manage="canManage"
            @decide="onDecide"
          />
          <MembersPanel
            v-else-if="tab === 'members'"
            :members="project.members"
            :can-manage="canManage"
            @remove="onRemove"
          />
          <OutcomesPanel
            v-else-if="tab === 'outcomes'"
            :outcomes="project.outcomes"
            :can-manage="canEditOutcomes"
            @resubmit="onResubmit"
          />
        </section>
      </template>
    </main>
  </div>
</template>

<script>
import { fetchWorkspaceProject } from "@shared/data/workspace.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import WorkspaceHeader from "../../components/shell/WorkspaceHeader.vue";
import StatusTag from "../../components/shell/StatusTag.vue";
import SchedulePanel from "../../components/manage/SchedulePanel.vue";
import RecruitmentPanel from "../../components/manage/RecruitmentPanel.vue";
import MembersPanel from "../../components/manage/MembersPanel.vue";
import OutcomesPanel from "../../components/manage/OutcomesPanel.vue";

const TABS = [
  { label: "行程", value: "schedule" },
  { label: "招募", value: "recruitment" },
  { label: "成员", value: "members" },
  { label: "成果", value: "outcomes" },
];

export default {
  name: "ProjectManage",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseButton,
    BaseEmpty,
    BaseLoading,
    WorkspaceHeader,
    StatusTag,
    SchedulePanel,
    RecruitmentPanel,
    MembersPanel,
    OutcomesPanel,
  },
  data() {
    return { project: null, loading: true, tab: "schedule", tabs: TABS };
  },
  computed: {
    // 模拟权限：仅负责人可管理招募/成员。
    canManage() {
      return !!this.project && this.project.viewerRole === "owner";
    },
    // 成果可由负责人或队员维护。
    canEditOutcomes() {
      return !!this.project && ["owner", "member"].includes(this.project.viewerRole);
    },
  },
  watch: {
    "$route.params.id": "load",
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.project = await fetchWorkspaceProject(this.$route.params.id);
      this.loading = false;
    },
    onDecide({ id, status }) {
      const a = this.project.applications.find((x) => x.id === id);
      if (a) a.status = status;
    },
    onRemove(id) {
      const m = this.project.members.find((x) => x.id === id);
      if (m) m.status = "removed";
    },
    onResubmit(id) {
      const o = this.project.outcomes.find((x) => x.id === id);
      if (o) o.status = "pending";
    },
  },
};
</script>

<style scoped>
.manage {
  position: relative;
  min-height: 100%;
}
.manage__main {
  position: relative;
  z-index: 1;
  max-width: 52rem;
  margin: 0 auto;
  padding: 2rem 2rem 4rem;
}
.manage__back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 1.4rem;
}
.manage__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.manage__title-row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.manage__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
}
.manage__summary {
  margin-top: 0.6rem;
  font-size: 0.92rem;
  line-height: 1.6;
  opacity: 0.85;
}
.manage__top-actions {
  margin-top: 1rem;
}
.manage__readonly {
  font-size: 0.82rem;
  opacity: 0.6;
}
.manage__tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-top: 1.8rem;
  border-bottom: 1px solid var(--border);
}
.manage__tab {
  font-family: inherit;
  font-size: 0.9rem;
  padding: 0.6rem 1rem;
  border: none;
  background: transparent;
  color: color-mix(in srgb, var(--ink) 70%, transparent);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: color 0.2s, border-color 0.2s;
}
.manage__tab:hover {
  color: var(--pencil);
}
.manage__tab.is-active {
  color: var(--pencil);
  border-bottom-color: var(--pencil);
}
.manage__panel {
  margin-top: 1.6rem;
}
@media (prefers-reduced-motion: reduce) {
  .manage__tab {
    transition: none;
  }
}
</style>
