<!-- 行为异常检测：被标记的用户与内容列表，以及处置入口。 -->
<template>
  <div class="gov__main">
    <HeadingSeparator :caption="$t('superadmin.governance.caption')" />
    <h1 class="gov__title">{{ $t("superadmin.governance.title") }}</h1>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />
    <OpsLoadError v-else-if="loadFailed || stale" :stale="stale" @retry="load()" />

    <template v-if="!loading && !loadFailed">
      <section class="gov__section">
        <h2 class="gov__sec-title">{{ $t("superadmin.governance.flaggedUsers") }}</h2>
        <BaseEmpty v-if="!users.length" :text="$t('superadmin.governance.emptyUsers')" icon="check" />
        <ul v-else class="gov__list">
          <li v-for="u in users" :key="u.id">
            <BaseCard pad="md" radius="4px">
              <div class="gov__row">
                <div class="gov__user">
                  <div class="gov__id">
                    <span class="gov__name">{{ u.name }}</span>
                    <span class="gov__account">{{ u.email || "-" }} · ID {{ u.userId }}</span>
                    <span class="gov__reason">{{ u.reason }}</span>
                  </div>
                  <div class="gov__tags">
                    <OpsTag :status="u.status === 'active' ? 'pending' : u.status">
                      {{ governanceStatus(u.status) }}
                    </OpsTag>
                    <OpsTag v-if="u.accountStatus" :status="u.accountStatus">
                      {{ u.accountStatus === "disabled" ? $t("superadmin.governance.accountDisabled") : $t("superadmin.governance.accountActive") }}
                    </OpsTag>
                  </div>
                </div>
                <BaseButton variant="outline" size="sm" @click="viewUser(u)">
                  {{ $t("superadmin.governance.viewUser") }}
                </BaseButton>
                <BaseButton
                  v-if="u.unlockAvailable"
                  variant="solid"
                  size="sm"
                  :disabled="saving"
                  @click="unlock(u)"
                >
                  {{ $t("superadmin.governance.unlockLogin") }}
                </BaseButton>
                <BaseButton
                  v-if="u.status === 'active'"
                  variant="outline"
                  size="sm"
                  :disabled="saving"
                  @click="dispose(u, $t('superadmin.governance.kindUser'))"
                >
                  {{ $t("superadmin.governance.disposeUser") }}
                </BaseButton>
                <BaseButton
                  v-if="u.status !== 'allowlisted'"
                  variant="outline"
                  size="sm"
                  :disabled="saving"
                  @click="setAllowlist(u, true)"
                >
                  {{ $t("superadmin.governance.allowlist") }}
                </BaseButton>
                <BaseButton
                  v-if="u.status === 'allowlisted'"
                  variant="outline"
                  size="sm"
                  :disabled="saving"
                  @click="setAllowlist(u, false)"
                >
                  {{ $t("superadmin.governance.removeAllowlist") }}
                </BaseButton>
                <BaseButton
                  v-if="u.canDisable"
                  variant="outline"
                  size="sm"
                  :disabled="saving"
                  @click="pendingDisable = u"
                >
                  {{ $t("superadmin.governance.disableUser") }}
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
                <OpsTag :status="c.status === 'active' ? 'pending' : c.status">
                  {{ c.status === "active" ? $t("superadmin.governance.statusActive") : $t("superadmin.governance.statusHandled") }}
                </OpsTag>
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

    <BaseDialog
      :open="Boolean(pendingDisable)"
      :title="$t('superadmin.governance.disableTitle')"
      size="sm"
      @close="!saving && (pendingDisable = null)"
    >
      {{ $t("superadmin.governance.disableConfirm", { name: pendingDisable ? pendingDisable.name : "" }) }}
      <template #footer>
        <BaseButton variant="outline" :disabled="saving" @click="pendingDisable = null">{{ $t("superadmin.users.cancel") }}</BaseButton>
        <BaseButton tone="danger" :disabled="saving" @click="disablePendingUser">{{ $t("superadmin.governance.disableUser") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import {
  fetchGovernance,
  disposeGovernanceFlag,
  unlockLoginFromGovernance,
  allowlistGovernanceUser,
  removeGovernanceUserAllowlist,
  disableGovernanceUser,
} from "@shared/data/superadmin.js";
import OpsLoadError from "../../components/feedback/OpsLoadError.vue";
import autoRefresh from "../../mixins/auto-refresh.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import OpsTag from "../../components/feedback/OpsTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "SuperadminGovernance",
  mixins: [autoRefresh],
  components: { OpsLoadError, HeadingSeparator, BaseCard, OpsTag, BaseButton, BaseDialog, BaseEmpty, BaseLoading },
  data() {
    return {
      users: [],
      content: [],
      saving: false,
      showResult: false,
      resultBody: "",
      pendingDisable: null,
    };
  },
  computed: {
    refreshPaused() {
      return this.saving || this.showResult || Boolean(this.pendingDisable);
    },
  },
  methods: {
    fetchSnapshot: fetchGovernance,
    applySnapshot({ flaggedUsers, flaggedContent }) {
      this.users = flaggedUsers;
      this.content = flaggedContent;
    },
    startSaving() {
      this.cancelRefresh();
      this.saving = true;
    },
    async dispose(item, kind) {
      if (this.saving) return;
      this.startSaving();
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
    async unlock(item) {
      if (this.saving) return;
      this.startSaving();
      try {
        const updated = await unlockLoginFromGovernance(item.id);
        item.status = updated.status;
        item.unlockAvailable = false;
        this.resultBody = this.$t("superadmin.governance.unlockResult");
      } catch (e) {
        this.resultBody = this.$t("superadmin.common.actionFailed");
      } finally {
        this.saving = false;
        this.showResult = true;
      }
    },
    governanceStatus(status) {
      if (status === "active") return this.$t("superadmin.governance.statusActive");
      if (status === "allowlisted") return this.$t("superadmin.governance.statusAllowlisted");
      return this.$t("superadmin.governance.statusHandled");
    },
    viewUser(item) {
      this.$router.push(this.$loc({ name: this.$routes.superadmin.users.detail, params: { userId: item.userId } }));
    },
    async setAllowlist(item, enabled) {
      if (this.saving) return;
      this.startSaving();
      try {
        const updated = enabled
          ? await allowlistGovernanceUser(item.id)
          : await removeGovernanceUserAllowlist(item.id);
        item.status = updated.status;
        this.resultBody = this.$t(enabled
          ? "superadmin.governance.allowlistResult"
          : "superadmin.governance.removeAllowlistResult");
      } catch (e) {
        this.resultBody = this.$t("superadmin.common.actionFailed");
      } finally {
        this.saving = false;
        this.showResult = true;
      }
    },
    async disablePendingUser() {
      if (!this.pendingDisable || this.saving) return;
      const item = this.pendingDisable;
      this.startSaving();
      try {
        const updated = await disableGovernanceUser(item.id);
        item.status = updated.status;
        for (const flag of this.users) {
          if (flag.userId === item.userId) {
            flag.accountStatus = "disabled";
            flag.canDisable = false;
          }
        }
        this.resultBody = this.$t("superadmin.governance.disableResult");
      } catch (e) {
        this.resultBody = this.$t("superadmin.common.actionFailed");
      } finally {
        this.pendingDisable = null;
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
  padding: var(--page-heading-gap) 2rem 4rem;
}
.gov__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.gov__section { margin-top: 1.2rem; }
.gov__section + .gov__section { margin-top: 2rem; }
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
.gov__row, .gov__user, .gov__tags {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.gov__user { width: 100%; min-width: 0; }
.gov__tags { gap: 0.5rem; }
.gov__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
  min-width: 0;
  overflow-wrap: anywhere;
}
.gov__name {
  font-size: 1rem;
}
.gov__account, .gov__reason {
  font-size: 0.8rem;
  color: var(--ink-secondary);
  margin-top: 0.2rem;
}
@media (max-width: 40rem) { .gov__main { padding: var(--page-heading-gap) 1rem 3rem; } }
</style>
