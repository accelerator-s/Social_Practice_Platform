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
    this.refresh({ announce: false });
    this.connectStream();
    // SSE 断线或代理不支持时，轮询兜底仍能更新未读角标和通知列表。
    this._pollTimer = window.setInterval(() => {
      if (!document.hidden) this.refresh();
    }, 30000);
    window.addEventListener("focus", this.onFocus);
    window.addEventListener("social-practice-notifications-updated", this.onUnreadUpdated);
  },
  beforeDestroy() {
    window.removeEventListener("focus", this.onFocus);
    window.removeEventListener("social-practice-notifications-updated", this.onUnreadUpdated);
    if (this._pollTimer) window.clearInterval(this._pollTimer);
    if (this._stream) this._stream.close();
  },
  methods: {
    onFocus() {
      this.refresh();
    },
    onUnreadUpdated() {
      this.refresh();
    },
    connectStream() {
      if (typeof EventSource === "undefined") return;
      const stream = new EventSource("/api/account/notifications/stream");
      stream.addEventListener("notification", () => {
        this.refresh({ announce: false });
        window.dispatchEvent(new CustomEvent("social-practice-notifications-new"));
      });
      this._stream = stream;
    },
    async refresh({ announce = true } = {}) {
      try {
        const count = await fetchUnreadCount();
        const increased = count > this.unreadCount;
        this.unreadCount = count;
        if (announce && increased) {
          window.dispatchEvent(new CustomEvent("social-practice-notifications-new"));
        }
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
