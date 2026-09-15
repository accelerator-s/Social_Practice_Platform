<template>
  <span class="heading-separator">
    <span class="small-heading">{{ caption }}</span>
  </span>
</template>

<script>
export default {
  name: "HeadingSeparator",
  props: { caption: { type: String, default: "" } },
};
</script>

<style scoped>
.heading-separator {
  display: flex;
  width: fit-content;
  max-width: 100%;
  align-items: center;
  gap: 0.8rem;
}
.small-heading {
  font-size: 0.8rem;
  letter-spacing: 0.25em;
  text-transform: uppercase;
  color: var(--pencil);
}
.heading-separator::after {
  content: "";
  width: 3rem;
  flex-shrink: 0;
  height: 1px;
  background: var(--border);
}
</style>
