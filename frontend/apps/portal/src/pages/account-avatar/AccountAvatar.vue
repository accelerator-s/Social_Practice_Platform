<template>
  <div class="avatar-page">
    <main class="avatar-page__main">
      <BaseBackLink class="avatar-page__back" :to="$loc({ name: $routes.portal.account.profile })">
        {{ $t("portal.accountAvatar.back") }}
      </BaseBackLink>

      <div class="avatar-page__stage">
        <header class="avatar-page__header">
          <div class="avatar-page__heading">{{ $t("portal.accountAvatar.heading") }}</div>
        </header>

        <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />

        <BaseCard v-else as="section" class="avatar-page__card" pad="lg" radius="8px">
          <div class="avatar-page__preview">
            <img
              v-if="previewUrl"
              class="avatar-page__img"
              :src="previewUrl"
              :alt="user.name"
              @error="onPreviewError"
            />
            <div v-else class="avatar-page__fallback">
              {{ avatarInitial(user.name) }}
            </div>
            <button
              v-if="user.avatarUrl"
              class="avatar-page__remove"
              type="button"
              :aria-label="$t('portal.accountAvatar.remove')"
              :title="$t('portal.accountAvatar.remove')"
              :disabled="submitting"
              @click="onRemove"
            >
              <BaseIcon name="close" :size="13" />
            </button>
          </div>

          <p class="avatar-page__hint">{{ $t("portal.accountAvatar.hint") }}</p>

          <!-- accept 与大小预检只是体验层拦截，安全校验以后端字节级检查为准。 -->
          <div class="avatar-page__file-picker">
            <input
              id="avatar-file"
              ref="fileInput"
              class="avatar-page__file"
              type="file"
              accept="image/png,image/jpeg"
              @change="onFileChange"
            />
            <label class="avatar-page__file-label" for="avatar-file">
              {{ $t("portal.accountAvatar.chooseFile") }}
            </label>
            <p class="avatar-page__file-name">
              {{ file ? file.name : $t("portal.accountAvatar.noFileSelected") }}
            </p>
          </div>

          <p v-if="ok" class="avatar-page__ok">{{ $t("portal.accountAvatar.updated") }}</p>
          <p v-if="error" class="avatar-page__err">{{ error }}</p>

          <div class="avatar-page__actions">
            <BaseButton class="avatar-page__upload" variant="solid" :loading="submitting" :disabled="!file" @click="onUpload">
              {{ $t("portal.accountAvatar.upload") }}
            </BaseButton>
          </div>
        </BaseCard>
      </div>
    </main>
  </div>
</template>

<script>
import { fetchCurrentUser, uploadAvatar, removeAvatar } from "@shared/data/account.js";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";

const MAX_SIZE_BYTES = 2 * 1024 * 1024;
const ACCEPTED_TYPES = ["image/png", "image/jpeg"];

export default {
  name: "AccountAvatar",
  components: { BaseBackLink, BaseCard, BaseButton, BaseLoading, BaseIcon },
  data() {
    return {
      user: null,
      loading: true,
      submitting: false,
      file: null,
      localPreview: "",
      avatarBroken: false,
      ok: false,
      error: "",
    };
  },
  computed: {
    previewUrl() {
      if (this.localPreview) return this.localPreview;
      if (this.avatarBroken) return "";
      return (this.user && this.user.avatarUrl) || "";
    },
  },
  async created() {
    this.user = await fetchCurrentUser();
    this.loading = false;
  },
  beforeDestroy() {
    this.revokeLocalPreview();
  },
  methods: {
    avatarInitial(name) {
      const chars = Array.from(String(name || "?").trim());
      return chars[chars.length - 1] || "?";
    },
    onPreviewError() {
      // 本地选图预览失败不算头像损坏，只有远端头像 404 时才回退首字占位。
      if (!this.localPreview) this.avatarBroken = true;
    },
    onFileChange(event) {
      this.ok = false;
      this.error = "";
      const file = event.target.files && event.target.files[0];
      if (!file) {
        this.clearSelection();
        return;
      }
      if (!ACCEPTED_TYPES.includes(file.type)) {
        this.clearSelection();
        this.error = this.$t("portal.accountAvatar.invalidType");
        return;
      }
      if (file.size > MAX_SIZE_BYTES) {
        this.clearSelection();
        this.error = this.$t("portal.accountAvatar.tooLarge");
        return;
      }
      this.revokeLocalPreview();
      this.file = file;
      this.localPreview = URL.createObjectURL(file);
    },
    async onUpload() {
      if (!this.file) return;
      this.submitting = true;
      this.ok = false;
      this.error = "";
      try {
        this.user = await uploadAvatar(this.file);
        this.clearSelection();
        this.avatarBroken = false;
        this.ok = true;
      } catch (e) {
        this.error = e.message || this.$t("portal.accountAvatar.uploadFailed");
      } finally {
        this.submitting = false;
      }
    },
    async onRemove() {
      this.submitting = true;
      this.ok = false;
      this.error = "";
      try {
        this.user = await removeAvatar();
        this.clearSelection();
        this.ok = true;
      } catch (e) {
        this.error = e.message || this.$t("portal.accountAvatar.uploadFailed");
      } finally {
        this.submitting = false;
      }
    },
    clearSelection() {
      this.revokeLocalPreview();
      this.file = null;
      if (this.$refs.fileInput) this.$refs.fileInput.value = "";
    },
    revokeLocalPreview() {
      if (this.localPreview) {
        URL.revokeObjectURL(this.localPreview);
        this.localPreview = "";
      }
    },
  },
};
</script>

<style scoped>
.avatar-page {
  position: relative;
  min-height: 100%;
}
.avatar-page__main {
  position: relative;
  z-index: 1;
  min-height: 100%;
  padding: 4.8rem 2rem 4rem;
}
.avatar-page__back {
  margin-left: 0.1rem;
  margin-bottom: 1rem;
}
.avatar-page__stage {
  width: min(100%, 30rem);
  margin: 0 auto;
  transform: translateY(3rem);
}
.avatar-page__header {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.4rem;
  text-align: center;
}
.avatar-page__heading {
  font-weight: 700;
  font-size: clamp(1.65rem, 3vw, 2.15rem);
  line-height: 1.15;
  color: var(--ink);
}
.avatar-page__preview {
  display: flex;
  justify-content: center;
  position: relative;
  width: 8rem;
  margin: 0 auto;
}
.avatar-page__img,
.avatar-page__fallback {
  width: 8rem;
  height: 8rem;
  border-radius: 999px;
}
.avatar-page__remove {
  position: absolute;
  right: -0.15rem;
  bottom: -0.15rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.65rem;
  height: 1.65rem;
  padding: 0;
  border: 1px solid color-mix(in srgb, var(--danger) 55%, var(--surface));
  border-radius: 999px;
  background: var(--surface);
  color: var(--danger);
  box-shadow: 0 2px 6px var(--shadow);
  cursor: pointer;
  transition: background-color 0.18s ease, color 0.18s ease, transform 0.16s ease;
}
.avatar-page__remove:not(:disabled):hover {
  background: var(--danger);
  color: var(--surface);
  transform: scale(1.08) rotate(5deg);
}
.avatar-page__remove:not(:disabled):active {
  transform: scale(0.92);
}
.avatar-page__remove:focus-visible {
  outline: 2px solid color-mix(in srgb, var(--danger) 52%, transparent);
  outline-offset: 2px;
}
.avatar-page__remove:disabled {
  cursor: default;
  opacity: 0.55;
}
.avatar-page__img {
  object-fit: cover;
  border: 1px solid var(--border);
}
.avatar-page__fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 3.2rem;
  color: var(--pencil);
  background: color-mix(in srgb, var(--pencil) 18%, var(--surface));
  border: 1px solid color-mix(in srgb, var(--pencil) 32%, var(--border));
}
.avatar-page__hint {
  margin-top: 1.2rem;
  font-size: 0.82rem;
  line-height: 1.6;
  opacity: 0.65;
  text-align: center;
}
.avatar-page__file {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  clip-path: inset(50%);
  white-space: nowrap;
}
.avatar-page__file-picker {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 100%;
  margin-top: 1rem;
  gap: 0.45rem;
  text-align: center;
}
.avatar-page__file-label {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 8rem;
  padding: 0.38rem 0.78rem;
  border: 1px solid var(--pencil);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--pencil);
  font-size: 0.82rem;
  cursor: pointer;
  transition: background 0.2s, color 0.2s, transform 0.16s ease;
}
.avatar-page__file-label:hover {
  background: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-1px);
}
.avatar-page__file:focus-visible + .avatar-page__file-label {
  outline: 2px solid color-mix(in srgb, var(--pencil) 45%, transparent);
  outline-offset: 2px;
}
.avatar-page__file-name {
  max-width: 100%;
  overflow-wrap: anywhere;
  color: color-mix(in srgb, var(--ink) 62%, transparent);
  font-size: 0.74rem;
  line-height: 1.4;
}
.avatar-page__ok,
.avatar-page__err {
  margin-top: 0.8rem;
  font-size: 0.85rem;
  line-height: 1.6;
}
.avatar-page__ok {
  color: var(--ok);
}
.avatar-page__err {
  color: var(--danger);
  text-align: center;
}
.avatar-page__actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.8rem;
  margin-top: 1.2rem;
}
.avatar-page__upload {
  width: min(100%, 18rem);
}
@media (max-width: 48rem) {
  .avatar-page__main {
    padding-top: 4.4rem;
  }
  .avatar-page__stage {
    transform: none;
  }
  .avatar-page__file-label {
    width: min(100%, 12rem);
  }
}
</style>
