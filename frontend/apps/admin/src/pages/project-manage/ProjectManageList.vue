<!-- 项目管理：查看申报材料，控制项目的公开状态。 -->
<template>
  <div class="pm__main">
    <HeadingSeparator :caption="$t('admin.manage.caption')" />
    <h1 class="pm__title">{{ $t("admin.manage.title") }}</h1>
    <p class="pm__note">{{ $t("admin.manage.note") }}</p>

    <ReviewListTools v-model="search" :placeholder="$t('admin.common.projectSearch')" :count="shown.length" :loading="loading || busyIds.length > 0" @refresh="load" />
    <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

    <ReviewLoadError v-else-if="loadError" :message="loadError" @retry="load" />

    <template v-else>
      <BaseEmpty v-if="!shown.length" :text="$t('admin.manage.empty')" icon="alert" />
      <ul v-else class="pm__list">
        <li v-for="p in shown" :key="p.id">
          <BaseCard pad="md" radius="8px">
            <div class="pm__row">
              <div class="pm__id">
                <span class="pm__name">{{ p.name }}</span>
                <span class="pm__owner">{{ p.owner }} · {{ locationLine(p) }}</span>
              </div>
              <BaseTag :variant="p.status === 'online' ? 'surface' : 'solid'">
                {{ p.status === "online" ? $t("admin.manage.statusOnline") : $t("admin.manage.statusOffline") }}
              </BaseTag>
              <BaseButton
                variant="outline"
                size="sm"
                :loading="busyIds.includes(p.id)"
                :disabled="busyIds.includes(p.id)"
                @click="toggle(p)"
              >
                {{ p.status === "online" ? $t("admin.manage.takeOffline") : $t("admin.manage.putOnline") }}
              </BaseButton>
              <BaseButton variant="outline" size="sm" @click="view(p)">
                {{ $t("admin.common.viewDetail") }}
              </BaseButton>
            </div>
          </BaseCard>
        </li>
      </ul>
    </template>

    <BaseDialog :open="showResult" :title="$t('admin.manage.resultTitle')" size="sm" @close="showResult = false">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="showResult = false">{{ $t("admin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import ReviewLoadError from "../../components/review/ReviewLoadError.vue";
import ReviewListTools from "../../components/review/ReviewListTools.vue";
import { fetchManagedProjects, setManagedProjectStatus } from "@shared/data/admin.js";
import { locationLineLabel } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "ProjectManageList",
  components: {
    ReviewLoadError, ReviewListTools,
    HeadingSeparator,
    BaseCard,
    BaseTag,
    BaseButton,
    BaseDialog,
    BaseEmpty,
    BaseLoading,
  },
  data() {
    return {
      projects: [],
      search: "",
      loading: true,
      loadError: "",
      actionError: "",
      busyIds: [],
      showResult: false,
      resultBody: "",
    };
  },
  computed: {
    shown() {
      const query = this.search.trim().toLocaleLowerCase();
      return this.projects.filter((p) => [p.name, p.owner, this.locationLine(p)]
        .some((value) => String(value || "").toLocaleLowerCase().includes(query)));
    },
  },
  created() {
    this.load();
  },
  methods: {
    locationLine(p) {
      return locationLineLabel(p.locations, (key, params) => this.$t(key, params));
    },
    async load() {
      this.loading = true;
      this.loadError = "";
      try {
        this.projects = await fetchManagedProjects();
      } catch (e) {
        this.projects = [];
        this.loadError = e.message || this.$t("admin.manage.loadFailed");
      } finally {
        this.loading = false;
      }
    },
    async toggle(p) {
      if (this.busyIds.includes(p.id)) return;
      this.actionError = "";
      const status = p.status === "online" ? "offline" : "online";
      this.busyIds = [...this.busyIds, p.id];
      try {
        if (!await this.$confirm(this.$t("admin.common.toggleConfirm", {
          name: p.name,
          action: this.$t(status === "online" ? "admin.manage.putOnline" : "admin.manage.takeOffline"),
        }))) return;
        const updated = await setManagedProjectStatus(p.id, status);
        Object.assign(p, updated);
        this.resultBody =
          updated.status === "online"
            ? this.$t("admin.manage.resultOnline")
            : this.$t("admin.manage.resultOffline");
        this.showResult = true;
      } catch (e) {
        this.actionError = this.$notify(e.message || this.$t("admin.manage.actionFailed"));
      } finally {
        this.busyIds = this.busyIds.filter((id) => id !== p.id);
      }
    },
    view(p) {
      this.$router.push(this.$loc({ name: this.$routes.admin.projects.detail, params: { projectId: p.id } }));
    },
  },
};
</script>

<style scoped>
.pm__main {
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.pm__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
  margin-top: 0.6rem;
}
.pm__note {
  margin-top: 0.6rem;
  font-size: 0.875rem;
  color: var(--ink-secondary);
  line-height: 1.6;
}
.pm__error {
  margin-top: 1.2rem;
  color: var(--danger);
  font-size: 0.875rem;
  line-height: 1.6;
}
.pm__list {
  margin-top: 1.6rem;
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.pm__row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.pm__row >>> button.base-btn {
  min-height: 2.25rem;
  padding: 0.42rem 1rem;
  font-size: 0.875rem;
  min-width: 4.2rem;
  border-radius: 6px;
}
.pm__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.pm__name {
  font-size: 0.95rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
}
.pm__owner {
  font-size: 0.8rem;
  color: var(--ink-secondary);
  line-height: 1.5;
  margin-top: 0.2rem;
}
@media (max-width: 36rem) {
  .pm__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .pm__id {
    flex-basis: 100%;
  }
}
</style>
