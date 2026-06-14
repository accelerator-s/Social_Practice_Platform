<!-- 组件画廊总览 —— 单滚动长页，分区罗列全部共享 UI 组件及其状态。
     仅本地 dev，绝不参与正式构建。示例文本与数据均为写死的演示内容，不连后端。
     本页只做编排：背景 + 工具条 + 各 *Section 罗列；每个组件的状态在各 Section 内。 -->
<template>
  <div class="showcase">
    <PaperBackdrop />
    <main class="showcase__main">
      <ShowcaseNav />

      <header class="showcase__intro">
        <HeadingSeparator caption="SHOWCASE · DEV ONLY" />
        <h1 class="showcase__title">共享 UI 组件画廊</h1>
        <p class="showcase__sub">
          集中检阅 shared/components/ui 下全部组件及其各种状态。所有文案与数据均为写死的演示内容，
          不发请求、不连后端（模拟，非真实数据）。
        </p>
      </header>

      <ButtonsSection />
      <CardsSection />
      <TagsSection />
      <EmptySection />
      <GridSection />
      <LoadingSection />
      <DialogSection />
      <PaginationSection />
      <FormSection />
    </main>
  </div>
</template>

<script>
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import ShowcaseNav from "../../components/gallery/ShowcaseNav.vue";
import ButtonsSection from "../../components/gallery/ButtonsSection.vue";
import CardsSection from "../../components/gallery/CardsSection.vue";
import TagsSection from "../../components/gallery/TagsSection.vue";
import EmptySection from "../../components/gallery/EmptySection.vue";
import GridSection from "../../components/gallery/GridSection.vue";
import LoadingSection from "../../components/gallery/LoadingSection.vue";
import DialogSection from "../../components/gallery/DialogSection.vue";
import PaginationSection from "../../components/gallery/PaginationSection.vue";
import FormSection from "../../components/gallery/FormSection.vue";

export default {
  name: "ShowcaseHome",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    ShowcaseNav,
    ButtonsSection,
    CardsSection,
    TagsSection,
    EmptySection,
    GridSection,
    LoadingSection,
    DialogSection,
    PaginationSection,
    FormSection,
  },
};
</script>

<style scoped>
.showcase {
  position: relative;
  min-height: 100%;
}
.showcase__main {
  position: relative;
  z-index: 1;
  max-width: 64rem;
  margin: 0 auto;
  padding: 1.4rem 2rem 5rem;
}
.showcase__intro {
  margin-bottom: 3rem;
}
.showcase__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
  margin-top: 0.6rem;
}
.showcase__sub {
  margin-top: 0.8rem;
  font-size: 0.92rem;
  line-height: 1.7;
  opacity: 0.75;
  max-width: 46rem;
}
</style>
