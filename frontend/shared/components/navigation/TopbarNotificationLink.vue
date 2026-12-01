<template>
  <router-link
    v-if="to"
    class="base-topbar__icon-action"
    :to="to"
    :aria-label="$t('common.notifications')"
  >
    <BaseIcon name="bell" :size="22" />
    <span v-if="unreadCount" class="topbar-notification__badge">{{ unreadLabel }}</span>
  </router-link>
  <a
    v-else
    class="base-topbar__icon-action"
    :href="href"
    :aria-label="$t('common.notifications')"
  >
    <BaseIcon name="bell" :size="22" />
    <span v-if="unreadCount" class="topbar-notification__badge">{{ unreadLabel }}</span>
  </a>
</template>

<script>
import BaseIcon from "../ui/BaseIcon.vue";
import { fetchUnreadCount } from "../../data/account.js";

export default {
  name: "TopbarNotificationLink",
  components: { BaseIcon },
  props: {
    to: { type: [String, Object], default: null },
    href: { type: String, default: "" },
  },
  data() {
    return { unreadCount: 0 };
  },
  computed: {
    unreadLabel() {
      return this.unreadCount > 99 ? "99+" : String(this.unreadCount);
    },
  },
  mounted() {
    this.refresh();
    window.addEventListener("focus", this.refresh);
    window.addEventListener("social-practice-notifications-updated", this.refresh);
  },
  beforeDestroy() {
    window.removeEventListener("focus", this.refresh);
    window.removeEventListener("social-practice-notifications-updated", this.refresh);
  },
  methods: {
    async refresh() {
      try {
        this.unreadCount = await fetchUnreadCount();
      } catch (e) {
        this.unreadCount = 0;
      }
    },
  },
};
</script>

<style scoped>
.topbar-notification__badge {
  position: absolute;
  top: 2px;
  right: 0;
  min-width: 1.1rem;
  height: 1.1rem;
  padding: 0 0.25rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: var(--danger);
  color: white;
  font-size: 0.65rem;
  line-height: 1;
}
</style>
