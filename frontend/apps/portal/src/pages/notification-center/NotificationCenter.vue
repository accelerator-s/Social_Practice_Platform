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
          @click="markAllRead"
        >
          {{ $t("portal.notificationCenter.markAllRead", { n: unreadCount }) }}
        </BaseButton>
      </div>
      <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

      <BaseEmpty v-else-if="!list.length" :text="$t('portal.notificationCenter.empty')" icon="alert" />

      <ul v-else class="notice__list">
        <li v-for="n in list" :key="n.id">
          <BaseCard
            class="notice__item"
            :class="{ 'is-unread': !n.read }"
            pad="md"
            radius="3px"
            interactive
            @click.native="markRead(n)"
          >
            <div class="notice__row">
              <BaseTag variant="chip">{{ typeLabel(n.type) }}</BaseTag>
              <span class="notice__date">{{ formatDate(n.date) }}</span>
              <span v-if="!n.read" class="notice__dot" :aria-label="$t('portal.notificationCenter.unread')"></span>
            </div>
            <h2 class="notice__item-title">{{ n.title }}</h2>
            <p class="notice__body">{{ n.body }}</p>
          </BaseCard>
        </li>
      </ul>
    </main>
  </div>
</template>

<script>
import { fetchNotifications } from "@shared/data/account.js";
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
    return { list: [], loading: true };
  },
  computed: {
    unreadCount() {
      return this.list.filter((n) => !n.read).length;
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.list = await fetchNotifications();
      this.loading = false;
    },
    markRead(n) {
      n.read = true;
    },
    markAllRead() {
      this.list.forEach((n) => {
        n.read = true;
      });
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
  max-width: 48rem;
  margin: 0 auto;
  padding: 6rem 2rem 4rem;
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
  font-family: "ShipleyRegular", serif;
  font-size: clamp(2rem, 4vw, 3rem);
}
.notice__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
}
.notice__list {
  margin-top: 2rem;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
  list-style: none;
}
.notice__item {
  cursor: pointer;
}
.notice__item.is-unread {
  border-color: var(--pencil);
}
.notice__row {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}
.notice__date {
  font-size: 0.78rem;
  opacity: 0.55;
}
.notice__dot {
  width: 0.5rem;
  height: 0.5rem;
  border-radius: 999px;
  background: var(--pencil);
  margin-left: auto;
}
.notice__item-title {
  font-size: 1.05rem;
  margin-top: 0.6rem;
}
.notice__body {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.8;
  margin-top: 0.3rem;
}
</style>
