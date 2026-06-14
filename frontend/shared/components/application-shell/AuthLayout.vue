<!-- 账户页布局壳 —— 纸面背景 + 居中卡片。供登录/注册/邮箱验证/找回密码复用。
     不含 3D，纯 CSS 背景（PaperBackdrop）。标题/副标题/正文由调用方经 prop / slot 传入。 -->
<template>
  <div class="auth-layout">
    <PaperBackdrop />
    <main class="auth-layout__main">
      <BaseCard as="section" class="auth-layout__card" pad="lg" radius="8px">
        <header class="auth-layout__head">
          <p v-if="eyebrow" class="auth-layout__eyebrow">{{ eyebrow }}</p>
          <h1 class="auth-layout__title">{{ title }}</h1>
          <p v-if="subtitle" class="auth-layout__sub">{{ subtitle }}</p>
        </header>

        <slot />

        <footer v-if="$slots.footer" class="auth-layout__foot">
          <slot name="footer" />
        </footer>
      </BaseCard>
    </main>
  </div>
</template>

<script>
import PaperBackdrop from "../feedback/PaperBackdrop.vue";
import BaseCard from "../ui/BaseCard.vue";

export default {
  name: "AuthLayout",
  components: { PaperBackdrop, BaseCard },
  props: {
    title: { type: String, required: true },
    subtitle: { type: String, default: "" },
    eyebrow: { type: String, default: "" },
  },
};
</script>

<style scoped>
.auth-layout {
  position: relative;
  min-height: 100%;
}
.auth-layout__main {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 4rem 1.4rem;
}
.auth-layout__card {
  width: min(26rem, 100%);
}
.auth-layout__head {
  margin-bottom: 1.6rem;
}
.auth-layout__eyebrow {
  font-size: 0.72rem;
  letter-spacing: 0.2em;
  color: var(--pencil);
  margin-bottom: 0.5rem;
}
.auth-layout__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.auth-layout__sub {
  margin-top: 0.6rem;
  font-size: 0.88rem;
  line-height: 1.6;
  opacity: 0.7;
}
.auth-layout__foot {
  margin-top: 1.6rem;
  padding-top: 1.2rem;
  border-top: 1px solid var(--border);
  font-size: 0.85rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem 1rem;
}
</style>
