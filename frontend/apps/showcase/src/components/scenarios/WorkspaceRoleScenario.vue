<!-- 工作台角色场景：直接复用 workspace 的成员/招募/成果三块真实面板，按身份切换 canManage，
     观察负责人/队员/访客看到的差异。showcase 仅本地，可跨引用 workspace 展示组件（见边界脚本）。
     这里的成员/申请/成果都是写死的演示数据，不连后端、不持久化。 -->
<template>
  <GallerySection
    caption="Scenario · Workspace"
    desc="同一套工作台面板在不同项目身份下的差异：负责人可管理成员与招募，队员只能管理成果，访客只读。身份与数据均为模拟。"
  >
    <RoleSwitcher :value="role" @change="role = $event" />

    <div class="scn">
      <section class="scn__block">
        <h3 class="scn__h">成员管理</h3>
        <p class="scn__note">负责人可移除非负责人成员；队员与访客只读。</p>
        <MembersPanel :members="members" :can-manage="canManageTeam" @remove="onRemove" />
      </section>

      <section class="scn__block">
        <h3 class="scn__h">招募管理</h3>
        <p class="scn__note">负责人可通过 / 驳回报名；队员与访客只读。</p>
        <RecruitmentPanel :applications="applications" :can-manage="canManageTeam" @decide="onDecide" />
      </section>

      <section class="scn__block">
        <h3 class="scn__h">成果管理</h3>
        <p class="scn__note">负责人与队员可重新提交被驳回的成果；访客只读。</p>
        <OutcomesPanel :outcomes="outcomes" :can-manage="canManageOutcomes" @resubmit="onResubmit" />
      </section>
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "../gallery/GallerySection.vue";
import RoleSwitcher from "./RoleSwitcher.vue";
import MembersPanel from "../../../../workspace/src/components/manage/MembersPanel.vue";
import RecruitmentPanel from "../../../../workspace/src/components/manage/RecruitmentPanel.vue";
import OutcomesPanel from "../../../../workspace/src/components/manage/OutcomesPanel.vue";

// 写死的演示数据，仅用于展示三种身份下面板的差异，不连后端。
const MEMBERS = [
  { id: "m-01", name: "林知行", role: "负责人", studentId: "5190379001", status: "active" },
  { id: "m-02", name: "陈未央", role: "队员", studentId: "5190379042", status: "active" },
  { id: "m-03", name: "周自牧", role: "队员", studentId: "5190379077", status: "active" },
];
const APPLICATIONS = [
  { id: "a-01", name: "赵今朝", studentId: "5190379120", note: "擅长摄影与剪辑", status: "pending" },
  { id: "a-02", name: "孙长青", studentId: "5190379133", note: "有苗语基础", status: "pending" },
];
const OUTCOMES = [
  { id: "o-01", title: "苗绣工艺影像记录", type: "video", status: "approved" },
  { id: "o-02", title: "非遗传承人访谈实录", type: "article", status: "rejected" },
];

export default {
  name: "WorkspaceRoleScenario",
  components: {
    GallerySection,
    RoleSwitcher,
    MembersPanel,
    RecruitmentPanel,
    OutcomesPanel,
  },
  data() {
    return {
      role: "owner",
      members: MEMBERS.map((m) => ({ ...m })),
      applications: APPLICATIONS.map((a) => ({ ...a })),
      outcomes: OUTCOMES.map((o) => ({ ...o })),
    };
  },
  computed: {
    // 与 workspace 一致：负责人可管理成员/招募；负责人与队员可管理成果；访客只读。
    canManageTeam() {
      return this.role === "owner";
    },
    canManageOutcomes() {
      return this.role === "owner" || this.role === "member";
    },
  },
  methods: {
    onRemove(id) {
      const m = this.members.find((x) => x.id === id);
      if (m) m.status = "removed";
    },
    onDecide({ id, status }) {
      const a = this.applications.find((x) => x.id === id);
      if (a) a.status = status;
    },
    onResubmit(id) {
      const o = this.outcomes.find((x) => x.id === id);
      if (o) o.status = "pending";
    },
  },
};
</script>

<style scoped>
.scn {
  display: flex;
  flex-direction: column;
  gap: 2rem;
  width: 100%;
}
.scn__block {
  width: 100%;
}
.scn__h {
  font-size: 1.02rem;
  margin-bottom: 0.3rem;
}
.scn__note {
  font-size: 0.82rem;
  opacity: 0.6;
  margin-bottom: 0.9rem;
  line-height: 1.6;
}
</style>
