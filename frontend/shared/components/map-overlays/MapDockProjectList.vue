<!-- 停靠面板的多项目列表：同一坐标点上的项目，点选切换下方详情。 -->
<template>
  <nav class="map-dock-projects" :aria-label="$t('common.map.projectList')">
    <button
      v-for="project in projects"
      :key="project.id"
      type="button"
      class="map-dock-projects__item"
      :class="{ active: project.active }"
      @click="$emit('select-project', project.id)"
    >
      {{ project.name }}
    </button>
  </nav>
</template>

<script>
export default {
  name: "MapDockProjectList",
  props: {
    projects: {
      type: Array,
      default: () => [],
    },
  },
};
</script>

<style>
.map-dock-projects {
  display: grid;
  gap: 0.42rem;
}
.map-dock-projects__item {
  display: block;
  width: 100%;
  padding: 0.52rem 0.66rem;
  border: 1px solid color-mix(in srgb, var(--pencil) 16%, transparent);
  border-radius: 7px;
  background: transparent;
  color: var(--ink);
  font: inherit;
  font-size: 0.86rem;
  line-height: 1.35;
  text-align: left;
  white-space: normal;
  overflow-wrap: anywhere;
  cursor: pointer;
  transition: border-color 0.2s, background-color 0.2s;
}
.map-dock-projects__item:hover {
  border-color: color-mix(in srgb, var(--pencil) 42%, transparent);
}
.map-dock-projects__item.active {
  border-color: var(--pencil);
  background: color-mix(in srgb, var(--pencil) 8%, transparent);
}
</style>
