<!-- 停靠面板的选中项目详情：封面 + 标题 + 一句简介 + 该地点的全部活动+ 出口按钮。 -->
<template>
  <transition name="dock-pane" mode="out-in">
    <article :key="selected.id" class="map-dock-pane">
      <ContentImage class="map-dock-pane__cover" :src="selected.cover" :alt="$t('common.map.previewAlt', { name: selected.name })" />
      <h4 class="map-dock-pane__name">{{ selected.name }}</h4>
      <ExpandableText v-if="selected.summary" :text="selected.summary" class="map-dock-pane__summary" />
      <ActivityRegistrationPanel :key="selected.id" :project-id="selected.id" :initial-activities="selected.activities" :location-seqs="selected.locationSeqs" @membership-change="membership = $event" />
      <div class="map-dock-pane__actions">
        <BaseButton size="sm" variant="outline"
          @click="$emit('open-project', selected.id)"
        >
          {{ $t(membership && membership.canApply ? "portal.projectMembership.apply" : "common.map.viewProject") }}
        </BaseButton>

      </div>
    </article>
  </transition>
</template>

<script>
import ActivityRegistrationPanel from "../activities/ActivityRegistrationPanel.vue";
import BaseButton from "../ui/BaseButton.vue";
import ExpandableText from "../ui/ExpandableText.vue";
import ContentImage from "../ui/ContentImage.vue";

export default {
  name: "MapDockProjectPane",
  components: { ContentImage, ActivityRegistrationPanel, BaseButton, ExpandableText },
  data() { return { membership: null }; },
  watch: { "selected.id"() { this.membership = null; } },
  props: {
    selected: {
      type: Object,
      required: true,
    },
  },
};
</script>

<style>
.map-dock-pane {
  display: grid;
  gap: 0.875rem;
}
.map-dock-pane__cover {
  overflow: hidden;
  border-radius: 7px;
  background: var(--placeholder);
}
/* 封面比例不固定，按原比例完整展示，超高时留白不裁剪 */
.map-dock-pane__cover img {
  width: 100%;
  height: auto;
  max-height: 12rem;
  display: block;
  object-fit: contain;
}
.map-dock-pane__name {
  margin: 0;
  font-size: 1.05rem;
  line-height: 1.4;
  font-weight: 700;
}
.map-dock-pane__summary {
  margin: 0;
  font-size: 0.84rem;
  line-height: 1.75;
  color: color-mix(in srgb, var(--ink) 76%, transparent);
}
.map-dock-pane__actions {
  display: flex;
  gap: 0.55rem;
  margin-top: 0.25rem;
}
.dock-pane-enter-active,
.dock-pane-leave-active {
  transition: opacity 0.2s ease, transform 0.24s ease;
}
.dock-pane-enter,
.dock-pane-leave-to {
  opacity: 0;
  transform: translate3d(0, 8px, 0);
}

@media (max-width: 48rem) {
  .map-dock-pane__cover img {
    max-height: 9rem;
  }
}
</style>
