<!-- 身份切换器：在 负责人 / 队员 / 访客 之间切换，用来预览同一套界面在不同项目身份下的差异。
     viewerRole 是模拟字段，不是真实权限；正式 workspace 由数据下发，不放此切换器。 -->
<template>
  <div class="role">
    <span class="role__label">当前身份</span>
    <div class="role__chips">
      <button
        v-for="r in roles"
        :key="r.value"
        class="role__chip"
        :class="{ 'is-active': r.value === value }"
        type="button"
        @click="$emit('change', r.value)"
      >
        {{ r.label }}
      </button>
    </div>
  </div>
</template>

<script>
const ROLES = [
  { value: "owner", label: "负责人" },
  { value: "member", label: "队员" },
  { value: "viewer", label: "访客" },
];

export default {
  name: "RoleSwitcher",
  props: {
    value: { type: String, default: "owner" },
  },
  data() {
    return { roles: ROLES };
  },
};
</script>

<style scoped>
.role {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  flex-wrap: wrap;
  margin-bottom: 1.2rem;
}
.role__label {
  font-size: 0.82rem;
  letter-spacing: 0.08em;
  opacity: 0.7;
}
.role__chips {
  display: flex;
  gap: 0.4rem;
}
.role__chip {
  padding: 0.35rem 0.9rem;
  font-size: 0.85rem;
  color: var(--ink);
  background: transparent;
  border: 1px solid var(--border);
  border-radius: 999px;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s, background 0.2s;
}
.role__chip:hover {
  color: var(--pencil);
  border-color: var(--pencil);
}
.role__chip.is-active {
  color: var(--on-accent);
  background: var(--pencil);
  border-color: var(--pencil);
}
.role__chip:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}
</style>
