import { fetchCurrentUser } from "@shared/data/account.js";
import { readDeclaration, writeDeclaration, removeDeclaration } from "@shared/data/local-declarations.js";

export default {
  data() {
    return { localKey: "", localSaving: false, localError: "", restored: false };
  },
  mounted() { document.addEventListener("visibilitychange", this.flushWhenHidden); },
  beforeDestroy() {
    clearTimeout(this._localTimer);
    (this.form.inlineImages || []).forEach((image) => URL.revokeObjectURL(image.url));
    document.removeEventListener("visibilitychange", this.flushWhenHidden);
  },
  methods: {
    async restoreLocal() {
      const user = await fetchCurrentUser();
      this.localKey = `${user.id}:${this.isCreate ? "new" : this.$route.params.projectId}`;
      try {
        const saved = await readDeclaration(this.localKey);
        if (saved && this.canEdit) {
          const form = saved.form;
          form.inlineImages = (form.inlineImages || []).map((image) => {
            const url = URL.createObjectURL(image.file);
            form.content = form.content.split(image.url).join(url);
            return { ...image, url };
          });
          this.form = form;
          this.stepIndex = Math.max(0, Math.min(3, saved.stepIndex || 0));
          this.restored = true;
        }
      } catch (_) { this.localError = this.$notify(this.$t("portal.myProjectEdit.localFailed")); }
    },
    scheduleLocalSave() {
      clearTimeout(this._localTimer);
      this._localTimer = setTimeout(() => this.persistLocal(), 350);
    },
    async persistLocal() {
      clearTimeout(this._localTimer);
      if (!this.canEdit || this.submitted) return true;
      if (!this.localKey) {
        this.localError = this.$notify(this.$t("portal.myProjectEdit.localFailed"));
        return false;
      }
      if (!this.dirty) return !this.localError;
      const key = this.localKey;
      const revision = this.revision;
      const form = { ...JSON.parse(JSON.stringify({ ...this.form, coverFile: null, inlineImages: [] })), coverFile: this.form.coverFile, inlineImages: (this.form.inlineImages || []).map((image) => ({ ...image })) };
      const snapshot = { form, stepIndex: this.stepIndex };
      this.localSaving = true;
      const previous = this._localWrite || Promise.resolve();
      const write = previous.catch(() => {}).then(() => writeDeclaration(key, snapshot));
      this._localWrite = write;
      try {
        await write;
        if (this.localKey === key) {
          this.savedRevision = revision;
          this.localError = "";
        }
        return true;
      } catch (_) {
        this.localError = this.$notify(this.$t("portal.myProjectEdit.localFailed"));
        return false;
      } finally { if (this._localWrite === write) this.localSaving = false; }
    },
    flushWhenHidden() { if (document.visibilityState === "hidden") this.persistLocal(); },
    async clearLocal() {
      clearTimeout(this._localTimer);
      if (this._localWrite) await this._localWrite.catch(() => {});
      await removeDeclaration(this.localKey);
      this.savedRevision = this.revision;
    },
  },
};
