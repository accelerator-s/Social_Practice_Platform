<template>
  <GallerySection
    caption="Scenario · Workspace"
    desc="同一套工作台面板在负责人和队员身份下的差异：负责人可管理成员与招募，队员可维护成果。"
  >
    <RoleSwitcher :value="role" @change="role = $event" />

    <div class="scn">
      <section class="scn__block">
        <h3 class="scn__h">成员管理</h3>
        <p class="scn__note">负责人可移除非负责人成员。</p>
        <MembersPanel :members="members" :can-manage="canManageTeam" @remove="onRemove" />
      </section>

      <section class="scn__block">
        <h3 class="scn__h">招募管理</h3>
        <p class="scn__note">负责人可通过 / 驳回报名。</p>
        <RecruitmentPanel :applications="applications" :can-manage="canManageTeam" @decide="onDecide" />
      </section>

      <section class="scn__block">
        <h3 class="scn__h">成果管理</h3>
        <p class="scn__note">负责人与队员可重新提交被驳回的成果。</p>
        <OutcomesPanel :outcomes="outcomes" :can-manage="canManageOutcomes" @resubmit="onResubmit" />
      </section>
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "../gallery/GallerySection.vue";
import RoleSwitcher from "./RoleSwitcher.vue";
import MembersPanel from "../../../../portal/src/components/my-projects/manage/MembersPanel.vue";
import RecruitmentPanel from "../../../../portal/src/components/my-projects/manage/RecruitmentPanel.vue";
import OutcomesPanel from "../../../../portal/src/components/my-projects/manage/OutcomesPanel.vue";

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
