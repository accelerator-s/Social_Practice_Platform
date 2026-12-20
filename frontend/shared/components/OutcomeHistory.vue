<template>
  <section class="versions">
    <BaseButton size="sm" variant="outline" :aria-expanded="open" @click="toggle">
      {{ $t(open ? 'outcome.closeHistory' : 'outcome.history') }}
    </BaseButton>
    <div v-if="open" class="versions__body">
      <p v-if="busy" role="status">{{ $t('outcome.loading') }}</p>
      <p v-if="error" role="alert">{{ error }}</p>
      <ol>
        <li v-for="entry in entries" :key="entry.revision">
          <div class="versions__line">
            <strong>V{{ entry.revision }} · {{ entry.title }}</strong>
            <span>{{ $t('outcome.state.' + entry.status) }}</span>
            <span v-if="entry.restoredFrom">{{ $t('outcome.fromVersion', { n: entry.restoredFrom }) }}</span>
          </div>
          <div class="versions__meta">{{ time(entry.submittedAt) }} · {{ $t('outcome.' + entry.type) }} · {{ entry.categoryName || $t('outcome.uncategorized') }}</div>
          <p v-if="entry.reviewedAt">{{ $t('outcome.reviewed', { time: time(entry.reviewedAt) }) }} {{ entry.reviewNote }}</p>
          <div class="versions__line">
            <BaseButton size="sm" variant="outline" :disabled="busy" @click="view(entry)">
              {{ $t(selected === entry.revision ? 'outcome.hide' : 'outcome.viewVersion') }}
            </BaseButton>
            <BaseButton v-if="entry.revision !== latest" size="sm" variant="outline" :disabled="busy" @click="view(entry, true)">
              {{ $t('outcome.compare') }}
            </BaseButton>
            <BaseButton v-if="canRestore && entry.revision < latest" size="sm" :disabled="busy" @click="restore(entry)">
              {{ $t('outcome.restore') }}
            </BaseButton>
          </div>
          <div v-if="selected === entry.revision && details.length" class="versions__compare">
            <article v-for="detail in details" :key="detail.id">
              <h4>V{{ detail.revision }} · {{ detail.title }}</h4>
              <p>{{ detail.description }}</p>
              <p v-if="detail.originalFileName">{{ detail.originalFileName }}</p>
              <OutcomeMedia :item="detail" />
              <a v-if="download(detail)" :href="download(detail)" :download="detail.originalFileName">{{ $t('outcome.download') }}</a>
            </article>
          </div>
        </li>
      </ol>
    </div>
  </section>
</template>
<script>
import { apiPath, http } from "../data/http-client.js";
import { safeOutcomeUrl } from "../data/outcome-media.js";
import BaseButton from "./ui/BaseButton.vue";
import OutcomeMedia from "./OutcomeMedia.vue";

export default {
  name: "OutcomeHistory",
  components: { BaseButton, OutcomeMedia },
  props: {
    item: { type: Object, required: true },
    projectId: { type: [String, Number], default: null },
    editing: Boolean,
  },
  data: () => ({ open: false, entries: [], selected: null, details: [], busy: false, error: "" }),
  computed: {
    path() { return apiPath("/outcomes/" + encodeURIComponent(this.item.id) + "/versions"); },
    latest() { return this.entries[0]?.revision; },
    canRestore() { return this.projectId && !this.editing && this.item.canResubmit && this.latest === this.item.revision; },
  },
  methods: {
    time(value) { return new Date(value).toLocaleString(this.$i18n.locale === "zh" ? "zh-CN" : "en-US"); },
    download(detail) { return ["image", "video"].includes(detail.type) ? safeOutcomeUrl(detail.url) : ""; },
    async toggle() {
      if (this.busy) return;
      this.open = !this.open;
      this.selected = null;
      this.details = [];
      if (!this.open) return;
      this.entries = [];
      this.error = "";
      this.busy = true;
      try { this.entries = await http(this.path); }
      catch (error) { this.error = error.message; }
      finally { this.busy = false; }
    },
    async view(entry, compare = false) {
      if (!compare && this.selected === entry.revision) { this.selected = null; this.details = []; return; }
      this.error = "";
      this.busy = true;
      this.details = [];
      this.selected = entry.revision;
      try {
        const revisions = compare ? [entry.revision, this.latest] : [entry.revision];
        this.details = await Promise.all(revisions.map(async revision => ({
          ...await http(this.path + "/" + revision), revision,
        })));
      } catch (error) { this.error = error.message; this.selected = null; }
      finally { this.busy = false; }
    },
    async restore(entry) {
      if (!await this.$confirm(this.$t("outcome.restoreConfirm", { n: entry.revision }))) return;
      if (this.busy || !this.canRestore) return;
      this.error = "";
      this.busy = true;
      try {
        const path = "/workspace/projects/" + encodeURIComponent(this.projectId) + "/outcomes/" +
          encodeURIComponent(this.item.id) + "/versions/" + entry.revision + "/restore?expected=" + this.latest;
        const updated = await http(apiPath(path), { method: "POST" });
        this.$emit("restored", updated);
      } catch (error) { this.error = error.message; }
      finally { this.busy = false; }
    },
  },
};
</script>
<style scoped>
.versions { margin-top: .75rem; overflow-wrap: anywhere; }
.versions__body { margin: .6rem 0; }
.versions ol { list-style: none; padding: 0; margin: 0; }
.versions li { border-left: 2px solid var(--border); padding: .75rem 0 .75rem 1rem; }
.versions li:first-child { border-color: var(--pencil); }
.versions__line { display: flex; gap: .6rem; flex-wrap: wrap; align-items: center; }
.versions__meta, .versions p { font-size: .85rem; margin: .45rem 0; color: var(--ink-secondary); white-space: pre-wrap; }
.versions [role="alert"] { color: var(--danger); }
.versions__compare { display: grid; grid-template-columns: repeat(auto-fit,minmax(min(100%,18rem),1fr)); gap: 1rem; margin-top: .8rem; }
.versions article { min-width: 0; padding: .85rem; border: 1px solid var(--border); border-radius: var(--radius-sm); }
.versions h4 { margin: 0; }
</style>
