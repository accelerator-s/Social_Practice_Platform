<!-- 首页地图配置：选择在首页 3D 地图上高亮呈现的省份。
     配置读本地 seed，展示切换与保存仅改内存，刷新后还原。 -->
<template>
  <div class="mc__main">
    <HeadingSeparator :caption="$t('admin.mapConfig.caption')" />
    <h1 class="mc__title">{{ $t("admin.mapConfig.title") }}</h1>
    <p class="mc__note">{{ $t("admin.mapConfig.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

    <template v-else>
      <h2 class="mc__sec-title">{{ $t("admin.mapConfig.provincesTitle") }}</h2>
      <BaseEmpty v-if="!provinces.length" :text="$t('admin.mapConfig.empty')" icon="alert" />
      <ul v-else class="mc__list">
        <li v-for="p in provinces" :key="p.province">
          <BaseCard pad="md" radius="4px">
            <div class="mc__row">
              <div class="mc__id">
                <span class="mc__name">{{ p.province }}</span>
              </div>
              <BaseTag :variant="p.shown ? 'surface' : 'solid'">
                {{ p.shown ? $t("admin.mapConfig.shown") : $t("admin.mapConfig.hidden") }}
              </BaseTag>
              <BaseButton variant="outline" size="sm" @click="p.shown = !p.shown">
                {{ p.shown ? $t("admin.mapConfig.hide") : $t("admin.mapConfig.show") }}
              </BaseButton>
            </div>
          </BaseCard>
        </li>
      </ul>

      <div class="mc__actions">
        <BaseButton variant="solid" @click="save">{{ $t("admin.mapConfig.save") }}</BaseButton>
      </div>
    </template>

    <BaseDialog :open="showResult" :title="$t('admin.mapConfig.saved')" size="sm" @close="showResult = false">
      {{ $t("admin.mapConfig.savedBody") }}
      <template #footer>
        <BaseButton variant="solid" @click="showResult = false">{{ $t("admin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchMapProvinces } from "@shared/data/admin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";

export default {
  name: "MapConfig",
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
    return { provinces: [], loading: true, showResult: false };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.provinces = await fetchMapProvinces();
      this.loading = false;
    },
    save() {
      this.showResult = true;
    },
  },
};
</script>

<style scoped>
.mc__main {
  max-width: 52rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.mc__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.mc__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.mc__sec-title {
  font-size: 1.2rem;
  margin-top: 2rem;
  margin-bottom: 1rem;
}
.mc__list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.mc__row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.mc__id {
  display: flex;
  align-items: baseline;
  gap: 0.6rem;
  margin-right: auto;
}
.mc__name {
  font-size: 1.05rem;
}
.mc__actions {
  margin-top: 1.8rem;
}
</style>
