<!-- 首页地图配置：勾选要在首页 3D 地图展示的已发布项目，并策展其展示内容。 -->
<template>
  <div class="mc__main">
    <HeadingSeparator :caption="$t('admin.mapConfig.caption')" />
    <h1 class="mc__title">{{ $t("admin.mapConfig.title") }}</h1>
    <p class="mc__note">{{ $t("admin.mapConfig.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

    <ReviewLoadError v-else-if="loadError" :message="loadError" @retry="load" />

    <fieldset v-else :disabled="saving" class="mc__fieldset">
      <div class="mc__sec-head">
        <h2 class="mc__sec-title">{{ $t("admin.mapConfig.projectsTitle") }}</h2>
        <span class="mc__count">{{ $t("admin.mapConfig.selectedCount", { n: onMapCount }) }}</span>
      </div>

      <BaseEmpty v-if="!projects.length" :text="$t('admin.mapConfig.empty')" icon="alert" />
      <ul v-else class="mc__list">
        <li v-for="p in projects" :key="p.id">
          <BaseCard pad="md" radius="8px">
            <div class="mc__row">
              <div class="mc__id">
                <span class="mc__name">{{ p.name }}</span>
                <span class="mc__meta">{{ p.owner }} · {{ locationLine(p) }}</span>
              </div>
              <BaseTag :variant="p.onHomepage ? 'surface' : 'solid'">
                {{ p.onHomepage ? $t("admin.mapConfig.onMap") : $t("admin.mapConfig.offMap") }}
              </BaseTag>
              <BaseButton variant="outline" size="sm" @click="p.onHomepage = !p.onHomepage">
                {{ p.onHomepage ? $t("admin.mapConfig.removeFromMap") : $t("admin.mapConfig.addToMap") }}
              </BaseButton>
              <BaseButton variant="outline" size="sm" @click="toggleExpand(p.id)">
                {{ expanded.includes(p.id) ? $t("admin.mapConfig.collapse") : $t("admin.mapConfig.expand") }}
              </BaseButton>
            </div>

            <template v-if="expanded.includes(p.id)">
              <ProjectDisplayEditor :project="p" @change="p.display = $event" />
              <LocationImagePanel :project="p" @locations="p.locations = $event" />
            </template>
          </BaseCard>
        </li>
      </ul>

      <ul v-if="saveFailures.length" class="mc__failures" role="alert">
        <li v-for="failure in saveFailures" :key="failure.id">{{ failure.name }}：{{ failure.message }}</li>
      </ul>
      <div class="mc__actions">
        <BaseButton variant="solid" :loading="saving" :disabled="!hasChanges" @click="save">{{ $t("admin.mapConfig.save") }}</BaseButton>
      </div>
    </fieldset>

    <BaseDialog :open="showResult" :title="$t('admin.mapConfig.saved')" size="sm" @close="showResult = false">
      {{ $t("admin.mapConfig.savedBody") }}
      <template #footer>
        <BaseButton variant="solid" @click="showResult = false">{{ $t("admin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import ReviewLoadError from "../../components/review/ReviewLoadError.vue";
import { fetchPublishedProjects, saveProjectConfig } from "@shared/data/admin.js";
import { locationLineLabel } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ProjectDisplayEditor from "../../components/map-config/ProjectDisplayEditor.vue";
import LocationImagePanel from "../../components/map-config/LocationImagePanel.vue";

export default {
  name: "MapConfig",
  components: {
    ReviewLoadError,
    HeadingSeparator,
    BaseCard,
    BaseTag,
    BaseButton,
    BaseDialog,
    BaseEmpty,
    BaseLoading,
    ProjectDisplayEditor,
    LocationImagePanel,
  },
  data() {
    return { projects: [], loadError: "", loading: true, saving: false, error: "", saveFailures: [], savedConfigs: {}, showResult: false, expanded: [] };
  },
  computed: {
    hasChanges() {
      return this.projects.some((p) => this.configSnapshot(p) !== this.savedConfigs[p.id]);
    },
    onMapCount() {
      return this.projects.filter((p) => p.onHomepage).length;
    },
  },
  async beforeRouteLeave(to, from, next) {
    if (this.saving) { next(false); return; }
    if (this.hasChanges && !await this.$confirm(this.$t("admin.common.unsavedChanges"))) {
      next(false);
      return;
    }
    next();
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
      this.error = "";
      try {
        this.projects = await fetchPublishedProjects();
        this.savedConfigs = Object.fromEntries(this.projects.map((p) => [p.id, this.configSnapshot(p)]));
      } catch (e) { this.loadError = e.message || this.$t("admin.common.loadFailed"); }
      finally { this.loading = false; }
    },
    toggleExpand(id) {
      const i = this.expanded.indexOf(id);
      if (i === -1) this.expanded.push(id);
      else this.expanded.splice(i, 1);
    },
    configSnapshot(project) {
      return JSON.stringify({ onHomepage: project.onHomepage, display: project.display });
    },
    async save() {
      if (this.saving || !this.hasChanges) return;
      this.saving = true;
      this.error = "";
      this.saveFailures = [];
      const changed = this.projects.filter((p) => this.configSnapshot(p) !== this.savedConfigs[p.id]);
      const results = await Promise.all(changed.map(async (project) => {
        const snapshot = this.configSnapshot(project);
        try {
          await saveProjectConfig(project.id, JSON.parse(snapshot));
          this.$set(this.savedConfigs, project.id, snapshot);
          return null;
        } catch (e) { return { id: project.id, name: project.name, message: e.message }; }
      }));
      this.saveFailures = results.filter(Boolean);
      this.$notify(this.saveFailures.map(failure => `${failure.name}：${failure.message}`));
      this.saving = false;
      this.showResult = !this.saveFailures.length;
    },
  },
};
</script>

<style scoped>
.mc__failures { color: var(--danger); margin: 1rem 0; padding-left: 1.2rem; }
.mc__fieldset { border: 0; min-width: 0; }
.mc__main {
  max-width: 64rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}
.mc__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.mc__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.mc__sec-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 1rem;
  margin-top: 2rem;
  margin-bottom: 1rem;
}
.mc__sec-title {
  font-size: 1.2rem;
}
.mc__count {
  font-size: 0.82rem;
  opacity: 0.6;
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
  flex-direction: column;
  gap: 0.2rem;
  margin-right: auto;
}
.mc__name {
  font-size: 1.05rem;
}
.mc__meta {
  font-size: 0.78rem;
  opacity: 0.55;
}
.mc__actions {
  margin-top: 1.8rem;
}
@media (max-width: 36rem) {
  .mc__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .mc__id {
    flex-basis: 100%;
  }
}
</style>
