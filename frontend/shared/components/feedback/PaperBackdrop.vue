<template>
  <div class="paper-backdrop" aria-hidden="true">
    <div class="paper-grid"></div>
    <div class="paper-glow"></div>
  </div>
</template>

<script>
// 轻量纸面背景 —— 供 workspace / review / showcase 复用，延续 portal 的纸底 + 墨绿
// 视觉，但完全用 CSS 渐变 + 网格实现，不加载 Three.js。颜色全部走主题 CSS 变量，
// 自动适配亮/暗模式。
export default {
  name: "PaperBackdrop",
};
</script>

<style scoped>
.paper-backdrop {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  background: var(--paper);
  overflow: hidden;
}
/* 手绘网格：墨绿描边色的极淡格线，呼应地图省界质感。 */
.paper-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, var(--border) 1px, transparent 1px),
    linear-gradient(to bottom, var(--border) 1px, transparent 1px);
  background-size: 46px 46px;
  opacity: 0.55;
  -webkit-mask-image: radial-gradient(
    ellipse at 50% 38%,
    rgba(0, 0, 0, 0.9),
    transparent 78%
  );
  mask-image: radial-gradient(
    ellipse at 50% 38%,
    rgba(0, 0, 0, 0.9),
    transparent 78%
  );
}
/* 纸面渐隐光晕：顶部偏暖，底部纸色，营造与 portal 一致的层次。 */
.paper-glow {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(
      circle at 50% 12%,
      color-mix(in srgb, var(--pencil) 14%, transparent),
      transparent 60%
    ),
    radial-gradient(
      circle at 82% 88%,
      color-mix(in srgb, var(--ok) 10%, transparent),
      transparent 55%
    );
}
@media (prefers-reduced-motion: reduce) {
  .paper-backdrop {
    transition: none;
  }
}
</style>
