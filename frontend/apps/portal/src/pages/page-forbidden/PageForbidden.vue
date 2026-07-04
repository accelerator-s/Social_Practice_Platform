<template>
  <!-- 普通纸面背景（meta.gl:false，不加载 3D 地图）。 -->
  <div class="forbidden">
    <PaperBackdrop />
    <div class="box">
      <p class="code">403</p>
      <h1 class="title">{{ $t("ui.forbidden.title") }}</h1>
      <router-link class="cta" :to="$loc({ name: $routes.portal.home })">{{
        $t("ui.forbidden.back")
      }}</router-link>
    </div>
  </div>
</template>

<script>
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";

export default {
  name: "PageForbidden",
  components: { PaperBackdrop },
};
</script>

<style scoped>
/* 该元素同时承载 AppShell 的 .page-layer（absolute/inset:0/height:100%），此处只补居中布局。 */
.forbidden {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem;
  box-sizing: border-box;
}
.box {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  /* 行间距随页面高度自适应：矮屏收紧、高屏舒展。 */
  gap: clamp(0.8rem, 4vh, 2.4rem);
}
.code {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(3rem, 8vw, 6rem);
  line-height: 1;
  opacity: 0.72;
}
.title {
  font-size: 1.2rem;
}
.cta {
  display: inline-block;
  padding: 0.7rem 1.8rem;
  border: 1px solid var(--pencil);
  color: var(--pencil);
  border-radius: 3px;
  letter-spacing: 0.15em;
  font-size: 0.9rem;
  transition: background 0.2s, color 0.2s;
}
.cta:hover {
  background: var(--pencil);
  color: var(--on-accent);
}
</style>
