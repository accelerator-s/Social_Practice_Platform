<!-- 项目管理：对已上线项目做上下架与编辑入口。
     数据读本地 seed，上下架仅改内存，刷新后还原。 -->
<template>
  <div class="pm__main">
    <HeadingSeparator :caption="$t('admin.manage.caption')" />
    <h1 class="pm__title">{{ $t("admin.manage.title") }}</h1>
    <p class="pm__note">{{ $t("admin.manage.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

    <template v-else>
      <BaseEmpty v-if="!projects.length" :text="$t('admin.manage.empty')" icon="alert" />
      <ul v-else class="pm__list">
        <li v-for="p in projects" :key="p.id">
          <BaseCard pad="md" radius="4px">
            <div class="pm__row">
              <div class="pm__id">
                <span class="pm__name">{{ p.name }}</span>
                <span class="pm__owner">{{ p.owner }} · {{ p.province }}</span>
              </div>
              <BaseTag :variant="p.status === 'online' ? 'surface' : 'solid'">
                {{ p.status === "online" ? $t("admin.manage.statusOnline") : $t("admin.manage.statusOffline") }}
              </BaseTag>
              <BaseButton variant="outline" size="sm" @click="toggle(p)">
                {{ p.status === "online" ? $t("admin.manage.takeOffline") : $t("admin.manage.putOnline") }}
              </BaseButton>
              <BaseButton variant="pill" size="sm" @click="edit(p)">
                {{ $t("admin.manage.edit") }}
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
import { fetchManagedProjects } from "@shared/data/admin.js";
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
    HeadingSeparator,
    BaseCard,
    BaseTag,
    BaseButton,
    BaseDialog,
    BaseEmpty,
    BaseLoading,
  },
  data() {
    return { projects: [], loading: true, showResult: false, resultBody: "" };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.projects = await fetchManagedProjects();
      this.loading = false;
    },
    toggle(p) {
      p.status = p.status === "online" ? "offline" : "online";
      this.resultBody =
        p.status === "online"
          ? this.$t("admin.manage.resultOnline")
          : this.$t("admin.manage.resultOffline");
      this.showResult = true;
    },
    edit(p) {
      // 暂无独立编辑页，编辑入口先落到项目审核详情做只读查看。
      this.$router.push(this.$loc({ name: this.$routes.admin.projects.detail, params: { projectId: p.id } }));
    },
  },
};
</script>

<style scoped>
.pm__main {
  max-width: 52rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.pm__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.pm__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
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
.pm__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.pm__name {
  font-size: 1.05rem;
}
.pm__owner {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.2rem;
}
</style>
