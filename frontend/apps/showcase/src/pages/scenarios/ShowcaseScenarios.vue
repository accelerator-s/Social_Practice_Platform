<!-- 场景预演页 —— 在身份与视口宽度之间切换，预览界面差异。 -->
<template>
  <div class="scenarios">
    <PaperBackdrop />
    <main class="scenarios__main">
      <ShowcaseNav />

      <header class="scenarios__intro">
        <HeadingSeparator caption="SCENARIOS · DEV ONLY" />
        <h1 class="scenarios__title">场景预演</h1>
        <p class="scenarios__sub">
          切换项目身份与视口宽度，预览同一套界面在负责人 / 队员下的差异，以及窄屏到宽屏的布局。
        </p>
      </header>

      <ViewportFrame>
        <WorkspaceRoleScenario />
      </ViewportFrame>
    </main>
  </div>
</template>

<script>
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import ShowcaseNav from "../../components/gallery/ShowcaseNav.vue";
import ViewportFrame from "../../components/scenarios/ViewportFrame.vue";
import WorkspaceRoleScenario from "../../components/scenarios/WorkspaceRoleScenario.vue";

export default {
  name: "ShowcaseScenarios",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    ShowcaseNav,
    ViewportFrame,
    WorkspaceRoleScenario,
  },
};
</script>

<style scoped>
.scenarios {
  position: relative;
  min-height: 100%;
}
.scenarios__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: 1.4rem 2rem 5rem;
}
.scenarios__intro {
  margin-bottom: 2.4rem;
}
.scenarios__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.scenarios__sub {
  margin-top: 0.8rem;
  font-size: 0.92rem;
  line-height: 1.7;
  opacity: 0.75;
  max-width: 46rem;
}
</style>
