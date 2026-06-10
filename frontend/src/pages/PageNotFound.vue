<template>
  <!-- 内容叠加在常驻 WebGL 场景之上（meta.gl）。 -->
  <div class="notfound page-layer-inner">
    <div class="box">
      <p class="code">404</p>
      <h1 class="title">{{ $t("ui.notFound.title") }}</h1>
      <router-link class="cta" :to="{ name: 'Home' }">{{
        $t("ui.notFound.back")
      }}</router-link>
    </div>
  </div>
</template>

<script>
export default { name: "PageNotFound" };
</script>

<style scoped>
.notfound {
  position: relative;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
.box {
  position: absolute;
  top: 38%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
}
.code {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(3rem, 8vw, 6rem);
  opacity: 0.5;
}
.title {
  font-size: 1.2rem;
  margin: 0.6rem 0 1.6rem;
}
.cta {
  pointer-events: auto;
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
