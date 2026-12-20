import { fetchCurrentUser } from "@shared/data/account.js";

// 每个账号、项目和编辑目标独立保存。重提还绑定原版本，防止旧草稿覆盖新一轮修改。
let connection;
function database() {
  if (!connection) {
    connection = new Promise((resolve, reject) => {
      const request = indexedDB.open("social-practice-outcomes", 1);
      request.onupgradeneeded = () => request.result.createObjectStore("drafts");
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
  }
  return connection;
}

async function draft(key, mode, value) {
  const db = await database();
  return new Promise((resolve, reject) => {
    const tx = db.transaction("drafts", mode === "read" ? "readonly" : "readwrite");
    const store = tx.objectStore("drafts");
    const request = mode === "read" ? store.get(key) : mode === "delete" ? store.delete(key) : store.put(value, key);
    tx.oncomplete = () => resolve(request.result);
    tx.onabort = () => reject(tx.error);
  });
}

export default {
  props: { projectId: { type: [String, Number], required: true } },
  data: () => ({ draftKey: "", draftState: "checkingDraft", savedDraft: null, checkingDraft: true }),
  async created() {
    try {
      const user = await fetchCurrentUser();
      if (!user?.id) throw new Error();
      this.draftKey = [String(user.id), String(this.projectId), this.editingId || "new", this.item?.revision || 0];
      this.savedDraft = await draft(this.draftKey, "read");
      this.draftState = "";
    } catch {
      this.draftKey = "";
      this.draftState = "draftFailed";
    } finally { this.checkingDraft = false; }
  },
  watch: {
    form: {
      deep: true,
      handler() {
        if (!this.draftKey || this.checkingDraft || this.savedDraft || this.finishedDraft) return;
        clearTimeout(this.draftTimer);
        this.draftState = "savingDraft";
        this.draftTimer = setTimeout(() => this.saveDraft(), 450);
      },
    },
  },
  beforeDestroy() {
    clearTimeout(this.draftTimer);
    if (!this.finishedDraft && this.draftState === "savingDraft") this.saveDraft();
  },
  methods: {
    async saveDraft() {
      clearTimeout(this.draftTimer);
      if (!this.draftKey || this.savedDraft || this.finishedDraft) return;
      const seq = this.writeSeq = (this.writeSeq || 0) + 1;
      const modified = this.dirty;
      try {
        await draft(this.draftKey, modified ? "write" : "delete", {
          form: { ...this.form, resourceFiles: [...this.form.resourceFiles] },
          automaticTitle: this.automaticTitle, time: Date.now(),
        });
        if (seq === this.writeSeq) this.draftState = modified ? "draftSaved" : "";
      } catch { this.draftState = "draftFailed"; }
    },
    async clearDraft() {
      clearTimeout(this.draftTimer);
      if (!this.draftKey) return;
      try {
        await draft(this.draftKey, "delete");
        this.savedDraft = null;
        this.draftState = "";
      } catch { this.$notify(this.$t("outcome.removeFailed")); }
    },
    restoreDraft() {
      const { form, automaticTitle } = this.savedDraft;
      this.form = form;
      this.automaticTitle = automaticTitle;
      this.existingFile = this.item?.type === form.type ? this.item.originalFileName || "" : "";
      if (form.coverFile) this.coverPreview = URL.createObjectURL(form.coverFile);
      this.syncImagePreview();
      this.savedDraft = null;
      this.draftState = "draftSaved";
    },
  },
};
