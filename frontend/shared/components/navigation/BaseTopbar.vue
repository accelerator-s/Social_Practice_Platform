<template>
  <component
    :is="tag"
    class="base-topbar"
    :class="{ 'base-topbar--surface': surface }"
  >
    <slot />
  </component>
</template>

<script>
export default {
  name: "BaseTopbar",
  props: {
    tag: { type: String, default: "header" },
    surface: { type: Boolean, default: true },
  },
};
</script>

<style>
.base-topbar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: center;
  gap: 1rem;
  height: var(--topbar-height);
  padding: 0 2rem;
}
.base-topbar--surface {
  background-color: var(--surface);
  border-bottom: 1px solid var(--border);
}
.base-topbar__brand {
  grid-column: 1;
  justify-self: start;
  min-width: 0;
  color: var(--ink);
  font-size: 1.1rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  white-space: nowrap;
}
.base-topbar__primary {
  grid-column: 2;
  justify-self: center;
}
.base-topbar__actions {
  grid-column: 3;
  justify-self: end;
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.base-topbar__icon-action {
  position: relative;
  pointer-events: auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--ink);
  opacity: 0.8;
  cursor: pointer;
  transition: opacity 0.2s, background 0.2s, transform 0.16s ease;
}
.base-topbar__icon-action:hover {
  opacity: 1;
  background: var(--accent-soft);
  transform: scale(1.06);
}
.base-topbar__icon-action:active {
  transform: scale(0.94);
}
.base-topbar__icon-action:focus-visible {
  outline: 2px solid var(--pencil);
  outline-offset: 2px;
}
.base-topbar__account {
  position: relative;
}
.base-topbar__menu {
  position: absolute;
  top: calc(100% + 0.45rem);
  right: 0;
  width: 10rem;
  padding: 0.35rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 10px;
  box-shadow: 0 8px 24px var(--shadow);
}
.base-topbar__menu::before {
  content: "";
  position: absolute;
  right: 0;
  bottom: 100%;
  width: 100%;
  height: 0.45rem;
}
.base-topbar__menu-item {
  display: flex;
  width: 100%;
  align-items: center;
  padding: 0.62rem 0.75rem;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink);
  font-size: 0.9rem;
  letter-spacing: 0.06em;
  text-align: left;
  transition: color 0.18s ease, background-color 0.18s ease, transform 0.16s ease;
}
.base-topbar__menu-item:hover {
  color: var(--pencil);
  background: var(--accent-soft);
  transform: translateX(2px);
}
.topbar-menu-enter-active,
.topbar-menu-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.topbar-menu-enter,
.topbar-menu-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 48rem) {
  .base-topbar {
    padding-inline: 1rem;
  }
}
</style>
