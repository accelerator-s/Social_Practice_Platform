<!-- 行为异常检测：被标记的用户与内容列表，以及处置入口。 -->
<template>
  <div class="gov__main">
    <HeadingSeparator :caption="$t('superadmin.governance.caption')" />
    <h1 class="gov__title">{{ $t("superadmin.governance.title") }}</h1>
    <p class="gov__note">{{ $t("superadmin.governance.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <p v-else-if="loadFailed" class="gov__note">{{ $t("superadmin.common.loadFailed") }}</p>

    <template v-else>
      <section class="gov__section">
        <h2 class="gov__sec-title">{{ $t("superadmin.governance.flaggedUsers") }}</h2>
        <BaseEmpty v-if="!users.length" :text="$t('superadmin.governance.emptyUsers')" icon="check" />
        <ul v-else class="gov__list">
          <li v-for="u in users" :key="u.id">
            <BaseCard pad="md" radius="4px">
              <div class="gov__row">
                <div class="gov__id">
                  <span class="gov__name">{{ u.name }}</span>
                  <span class="gov__reason">{{ u.reason }}</span>
                </div>
                <BaseTag :variant="u.status === 'active' ? 'surface' : 'solid'">
                  {{ u.status === "active" ? $t("superadmin.governance.statusActive") : $t("superadmin.governance.statusHandled") }}
                </BaseTag>
                <BaseButton
                  v-if="u.status === 'active'"
                  variant="outline"
                  size="sm"
                  :disabled="saving"
                  @click="dispose(u, $t('superadmin.governance.kindUser'))"
                >
                  {{ $t("superadmin.governance.disposeUser") }}
                </BaseButton>
              </div>
            </BaseCard>
          </li>
        </ul>
      </section>

      <section class="gov__section">
        <h2 class="gov__sec-title">{{ $t("superadmin.governance.flaggedContent") }}</h2>
        <BaseEmpty v-if="!content.length" :text="$t('superadmin.governance.emptyContent')" icon="check" />
        <ul v-else class="gov__list">
          <li v-for="c in content" :key="c.id">
            <BaseCard pad="md" radius="4px">
              <div class="gov__row">
                <div class="gov__id">
                  <span class="gov__name">{{ c.title }}</span>
                  <span class="gov__reason">{{ c.reason }} · {{ c.project }}</span>
                </div>
                <BaseTag :variant="c.status === 'active' ? 'surface' : 'solid'">
                  {{ c.status === "active" ? $t("superadmin.governance.statusActive") : $t("superadmin.governance.statusHandled") }}
                </BaseTag>
                <BaseButton
                  v-if="c.status === 'active'"
                  variant="outline"
                  size="sm"
                  :disabled="saving"
                  @click="dispose(c, $t('superadmin.governance.kindContent'))"
                >
                  {{ $t("superadmin.governance.disposeContent") }}
                </BaseButton>
              </div>
            </BaseCard>
          </li>
        </ul>
      </section>
    </template>

    <BaseDialog :open="showResult" :title="$t('superadmin.governance.resultTitle')" size="sm" @close="showResult = false">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="showResult = false">{{ $t("superadmin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchGovernance, disposeGovernanceFlag } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "SuperadminGovernance",
  components: { HeadingSeparator, BaseCard, BaseTag, BaseButton, BaseDialog, BaseEmpty, BaseLoading },
  data() {
    return {
      users: [],
      content: [],
      loading: true,
      loadFailed: false,
      saving: false,
      showResult: false,
      resultBody: "",
    };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.loadFailed = false;
      try {
        const g = await fetchGovernance();
        this.users = g.flaggedUsers;
        this.content = g.flaggedContent;
      } catch (e) {
        this.loadFailed = true;
      } finally {
        this.loading = false;
      }
    },
    async dispose(item, kind) {
      if (this.saving) return;
      this.saving = true;
      try {
        const updated = await disposeGovernanceFlag(item.id);
        item.status = updated.status;
        this.resultBody = this.$t("superadmin.governance.resultBody", { kind });
      } catch (e) {
        this.resultBody = this.$t("superadmin.common.actionFailed");
      } finally {
        this.saving = false;
        this.showResult = true;
      }
    },
  },
};
</script>

<style scoped>
.gov__main {
  max-width: 52rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.gov__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.gov__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.gov__section {
  margin-top: 2rem;
}
.gov__sec-title {
  font-size: 1.2rem;
  margin-bottom: 1rem;
}
.gov__list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.gov__row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.gov__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.gov__name {
  font-size: 1rem;
}
.gov__reason {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.2rem;
}
</style>
