<template>
  <div class="notice">
    <main class="notice__main">
      <HeadingSeparator :caption="$t('portal.notificationCenter.caption')" />
      <div class="notice__head">
        <h1 class="notice__title">{{ $t("portal.notificationCenter.title") }}</h1>
        <BaseButton
          v-if="unreadCount"
          variant="outline"
          size="sm"
          :loading="markingAll"
          @click="markAllRead"
        >
          {{ $t("portal.notificationCenter.markAllRead", { n: unreadCount }) }}
        </BaseButton>
      </div>
      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="loadError" :text="loadError" icon="alert">
        <BaseButton variant="outline" size="sm" class="notice__retry" @click="load">
          {{ $t("portal.notificationCenter.retry") }}
        </BaseButton>
      </BaseEmpty>

      <BaseEmpty v-else-if="!list.length" :text="$t('portal.notificationCenter.empty')" icon="alert" />

      <template v-else>
        <ul class="notice__list">
          <li v-for="n in list" :key="n.id">
            <BaseCard
              class="notice__item"
              :class="{ 'is-unread': !n.read, 'is-busy': busyIds.includes(n.id) }"
              pad="md"
              radius="12px"
              interactive
              @click="openNotification(n)"
            >
              <div class="notice__row">
                <BaseTag variant="chip">{{ typeLabel(n.type) }}</BaseTag>
                <span class="notice__date">{{ formatDate(n.date) }}</span>
                <span v-if="!n.read" class="notice__dot" :aria-label="$t('portal.notificationCenter.unread')"></span>
              </div>
              <h2 class="notice__item-title">{{ notificationTitle(n) }}</h2>
              <p class="notice__body">{{ notificationBody(n) }}</p>
            </BaseCard>
          </li>
        </ul>
        <div v-if="hasMore" class="notice__more">
          <BaseButton variant="outline" size="sm" :loading="loadingMore" @click="loadMore">
            {{ $t("portal.notificationCenter.loadMore") }}
          </BaseButton>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import {
  fetchNotifications,
  fetchUnreadCount,
  markNotificationRead,
  markAllNotificationsRead,
} from "@shared/data/account.js";
import { adminProjectReviewUrl, adminOutcomeReviewUrl } from "@shared/navigation/app-links.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

const TYPE_KEYS = {
  registration: "portal.notificationCenter.typeRegistration",
  result: "portal.notificationCenter.typeResult",
  system: "portal.notificationCenter.typeSystem",
  project: "portal.notificationCenter.typeProject",
  membership: "portal.notificationCenter.typeMembership",
  account: "portal.notificationCenter.typeAccount",
  outcome: "portal.notificationCenter.typeResult",
};

const TEMPLATE_KEYS = {
  "activity.required": "activityRequired",
  "activity.deadline": "activityDeadline",
  "activity.start": "activityStart",
  "activity.incomplete": "activityIncomplete",
  "activity.incompleteOwner": "activityIncompleteOwner",
  "project.review.pending": "projectReviewPending",
  "project.review.approved": "projectReviewApproved",
  "project.review.rejected": "projectReviewRejected",
  "project.listing.online": "projectListingOnline",
  "project.listing.offline": "projectListingOffline",
  "membership.invited": "membershipInvited",
  "membership.invitation.accepted": "membershipInvitationAccepted",
  "membership.invitation.declined": "membershipInvitationDeclined",
  "membership.application.received": "membershipApplicationReceived",
  "membership.application.approved": "membershipApplicationApproved",
  "membership.application.rejected": "membershipApplicationRejected",
  "membership.leave.requested": "membershipLeaveRequested",
  "membership.leave.approved": "membershipLeaveApproved",
  "membership.leave.rejected": "membershipLeaveRejected",
  "membership.removed": "membershipRemoved",
  "registration.received": "registrationReceived",
  "registration.approved": "registrationApproved",
  "registration.rejected": "registrationRejected",
  "outcome.review.pending": "outcomeReviewPending",
  "outcome.approved": "outcomeApproved",
  "outcome.rejected": "outcomeRejected",
  "account.disabled": "accountDisabled",
  "account.enabled": "accountEnabled",
  "account.promotedAdmin": "accountPromotedAdmin",
  "account.revokedAdmin": "accountRevokedAdmin",
};

export default {
  name: "NotificationCenter",
  components: {
    HeadingSeparator,
    BaseCard,
    BaseTag,
    BaseButton,
    BaseEmpty,
    BaseLoading,
  },
  data() {
    return {
      list: [],
      totalUnread: 0,
      loading: true,
      loadError: "",
      actionError: "",
      markingAll: false,
      busyIds: [],
      nextCursor: null,
      hasMore: false,
      loadingMore: false,
      refreshing: false,
    };
  },
  computed: {
    unreadCount() {
      return this.totalUnread;
    },
  },
  created() {
    this.load();
  },
  mounted() {
    window.addEventListener("social-practice-notifications-new", this.onNewNotification);
  },
  beforeDestroy() {
    window.removeEventListener("social-practice-notifications-new", this.onNewNotification);
  },
  methods: {
    onNewNotification() {
      if (!document.hidden) this.refreshLatest();
    },
    // 实时推送只刷新最新一页并合并到列表顶部，不打断用户已加载的后续分页。
    async refreshLatest() {
      if (this.loading || this.refreshing) return;
      this.refreshing = true;
      try {
        const [result, unread] = await Promise.all([fetchNotifications(), fetchUnreadCount()]);
        this.totalUnread = unread;
        const known = new Set(this.list.map((item) => item.id));
        const incoming = result.items.filter((item) => !known.has(item.id));
        if (incoming.length) this.list = [...incoming, ...this.list];
      } catch (e) {
        // 实时刷新失败保留已展示列表，下一次推送或重新进入页面再重试。
      } finally {
        this.refreshing = false;
      }
    },
    async load() {
      this.loading = true;
      this.loadError = "";
      this.actionError = "";
      this.nextCursor = null;
      this.hasMore = false;
      try {
        const [result, unread] = await Promise.all([fetchNotifications(), fetchUnreadCount()]);
        this.totalUnread = unread;
        this.list = result.items;
        this.nextCursor = result.nextCursor;
        this.hasMore = result.hasMore;
      } catch (e) {
        this.list = [];
        this.loadError = this.$notify(e.message || this.$t("portal.notificationCenter.loadFailed"));
      } finally {
        this.loading = false;
      }
    },
    async loadMore() {
      if (this.loadingMore || !this.hasMore) return;
      this.actionError = "";
      this.loadingMore = true;
      try {
        const result = await fetchNotifications(this.nextCursor);
        this.list = [...this.list, ...result.items];
        this.nextCursor = result.nextCursor;
        this.hasMore = result.hasMore;
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("portal.notificationCenter.loadFailed"));
      } finally {
        this.loadingMore = false;
      }
    },
    async markRead(n) {
      if (n.read) return true;
      if (this.busyIds.includes(n.id)) return false;
      this.actionError = "";
      this.busyIds = [...this.busyIds, n.id];
      try {
        await markNotificationRead(n.id);
        n.read = true;
        this.totalUnread = Math.max(0, this.totalUnread - 1);
        window.dispatchEvent(new CustomEvent("social-practice-notifications-updated"));
        return true;
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("portal.notificationCenter.actionFailed"));
        return false;
      } finally {
        this.busyIds = this.busyIds.filter((id) => id !== n.id);
      }
    },
    async markAllRead() {
      if (this.markingAll) return;
      this.actionError = "";
      this.markingAll = true;
      try {
        await markAllNotificationsRead();
        this.totalUnread = 0;
        this.list.forEach((n) => {
          n.read = true;
        });
        window.dispatchEvent(new CustomEvent("social-practice-notifications-updated"));
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("portal.notificationCenter.actionFailed"));
      } finally {
        this.markingAll = false;
      }
    },
    async openNotification(n) {
      await this.markRead(n);
      if (n.templateKey === "project.review.pending" && n.resourceId) {
        window.location.assign(adminProjectReviewUrl(n.resourceId, { locale: this.$route.params.locale }));
        return;
      }
      if (n.templateKey === "outcome.review.pending" && n.resourceId) {
        window.location.assign(adminOutcomeReviewUrl(n.resourceId, { locale: this.$route.params.locale }));
        return;
      }
      const location = this.notificationLocation(n);
      if (location) this.$router.push(this.$loc(location)).catch(() => {});
    },
    notificationLocation(n) {
      if (n.templateKey?.startsWith("activity.") && n.resourceId) return { name: this.$routes.portal.projects.detail, params: { projectId: n.resourceId }, hash: '#activities' };
      if (n.templateKey && n.templateKey.startsWith("membership.")) {
        return { name: this.$routes.workspace.projects.list };
      }
      if (n.resourceType === "project" && n.resourceId) {
        return { name: this.$routes.workspace.projects.detail, params: { projectId: n.resourceId } };
      }
      if (n.resourceType === "account") return { name: this.$routes.portal.account.profile };
      return null;
    },
    notificationTitle(n) {
      if (!n.templateKey) return n.title;
      const key = TEMPLATE_KEYS[n.templateKey];
      return key ? this.$t(`portal.notificationTemplates.${key}.title`, n.params || {}) : n.templateKey;
    },
    notificationBody(n) {
      if (!n.templateKey) return n.body;
      const key = TEMPLATE_KEYS[n.templateKey];
      return key ? this.$t(`portal.notificationTemplates.${key}.body`, n.params || {}) : "";
    },
    typeLabel(type) {
      const key = TYPE_KEYS[type];
      return key ? this.$t(key) : this.$t("portal.notificationCenter.typeDefault");
    },
    formatDate(iso) {
      return String(iso).slice(0, 10);
    },
  },
};
</script>

<style scoped>
.notice {
  position: relative;
  min-height: 100%;
}
.notice__main {
  position: relative;
  z-index: 1;
  max-width: 56rem;
  margin: 0 auto;
  padding: var(--page-content-top) 2rem 4rem;
}
.notice__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  flex-wrap: wrap;
  margin-top: 0.6rem;
}
.notice__title {
  font-weight: 700;
  font-size: clamp(1.9rem, 3.4vw, 2.6rem);
}
.notice__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.notice__list {
  margin-top: 1.6rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  list-style: none;
}
.notice__item {
  cursor: pointer;
}
.notice__item.is-busy {
  pointer-events: none;
  opacity: 0.65;
}
.notice__item.is-unread {
  border-color: color-mix(in srgb, var(--pencil) 58%, var(--border));
  box-shadow: inset 3px 0 var(--pencil), 0 1px 3px var(--shadow);
}
.notice__row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}
.notice__date {
  font-size: 0.78rem;
  margin-left: auto;
  color: var(--ink-secondary);
  white-space: nowrap;
}
.notice__dot {
  width: 0.5rem;
  height: 0.5rem;
  flex: 0 0 auto;
  border-radius: 999px;
  background: var(--pencil);
}
.notice__item-title {
  font-size: 1.05rem;
  font-weight: 650;
  margin-top: 0.6rem;
}
.notice__body {
  font-size: 0.9rem;
  line-height: 1.6;
  color: var(--ink-secondary);
  margin-top: 0.3rem;
}
.notice__retry {
  margin-top: 1rem;
}
.notice__error {
  margin-top: 1.5rem;
  color: var(--danger);
  font-size: 0.85rem;
}
.notice__more {
  display: flex;
  justify-content: center;
  margin-top: 1.2rem;
}
@media (max-width: 36rem) {
  .notice__main {
    padding: var(--page-content-top) 1.1rem 3rem;
  }
  .notice__row {
    flex-wrap: wrap;
  }
}
</style>
