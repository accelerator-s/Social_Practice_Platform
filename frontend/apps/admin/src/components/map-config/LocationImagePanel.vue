<!-- 地点展示图配置：每个申报地点一行，可从项目图池挑选、上传新图或清除。
     操作即时保存，后端返回的 locations 通过 locations 事件回写给页面。 -->
<template>
  <div class="lip">
    <span class="lip__title">{{ $t("admin.mapConfig.locationImagesTitle") }}</span>
    <BaseEmpty
      v-if="!project.locations.length"
      :text="$t('admin.mapConfig.noLocations')"
      icon="alert"
    />
    <ul v-else class="lip__list">
      <li v-for="(loc, seq) in project.locations" :key="seq" class="lip__row">
        <div class="lip__head">
          <img v-if="loc.image" class="lip__current" :src="loc.image" alt="" />
          <span v-else class="lip__none">{{ $t("admin.mapConfig.locationNoImage") }}</span>
          <span class="lip__loc">{{ locationLabel(loc, seq) }}</span>
          <div class="lip__ops">
            <BaseButton variant="outline" size="sm" :disabled="busy" @click="togglePicker(seq)">
              {{ openSeq === seq ? $t("admin.mapConfig.collapse") : $t("admin.mapConfig.pickFromImages") }}
            </BaseButton>
            <BaseButton variant="outline" size="sm" :disabled="busy" @click="triggerUpload(seq)">
              {{ $t("admin.mapConfig.uploadImage") }}
            </BaseButton>
            <BaseButton
              v-if="loc.image"
              variant="outline"
              size="sm"
              :disabled="busy"
              @click="clear(seq)"
            >
              {{ $t("admin.mapConfig.clearImage") }}
            </BaseButton>
          </div>
        </div>

        <template v-if="openSeq === seq">
          <BaseEmpty v-if="!project.images.length" :text="$t('admin.mapConfig.noImages')" icon="alert" />
          <ul v-else class="lip__grid">
            <li
              v-for="img in project.images"
              :key="img.id"
              class="lip__tile"
              :class="{ 'is-picked': loc.image === img.src }"
              @click="pick(seq, img)"
            >
              <img class="lip__thumb" :src="img.src" :alt="img.label" />
              <span class="lip__label">{{ img.label }}</span>
              <span v-if="loc.image === img.src" class="lip__badge" aria-hidden="true">✓</span>
            </li>
          </ul>
        </template>
      </li>
    </ul>
    <input ref="file" class="lip__file" type="file" accept="image/*" @change="onFile" />
  </div>
</template>

<script>
import {
  pickLocationImage,
  uploadLocationImage,
  clearLocationImage,
} from "@shared/data/admin.js";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";

export default {
  name: "LocationImagePanel",
  components: { BaseButton, BaseEmpty },
  props: {
    project: { type: Object, required: true },
  },
  data() {
    return { openSeq: -1, uploadSeq: -1, busy: false };
  },
  methods: {
    locationLabel(loc, seq) {
      const label = [loc.city || loc.province, loc.address].filter(Boolean).join(" · ");
      return label || this.$t("admin.mapConfig.locationFallback", { n: seq + 1 });
    },
    togglePicker(seq) {
      this.openSeq = this.openSeq === seq ? -1 : seq;
    },
    triggerUpload(seq) {
      this.uploadSeq = seq;
      this.$refs.file.click();
    },
    async onFile(event) {
      const file = event.target.files && event.target.files[0];
      event.target.value = "";
      if (!file || this.uploadSeq < 0) return;
      await this.run(uploadLocationImage(this.project.id, this.uploadSeq, file));
      this.uploadSeq = -1;
    },
    async pick(seq, img) {
      if (this.busy || this.project.locations[seq].image === img.src) return;
      await this.run(pickLocationImage(this.project.id, seq, img.id));
    },
    async clear(seq) {
      await this.run(clearLocationImage(this.project.id, seq));
    },
    async run(request) {
      this.busy = true;
      try {
        const resp = await request;
        this.$emit("locations", resp.locations || []);
      } finally {
        this.busy = false;
      }
    },
  },
};
</script>

<style scoped>
.lip {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  margin-top: 1rem;
  padding-top: 1rem;
  border-top: 1px solid var(--border);
}
.lip__title {
  font-size: 0.85rem;
  letter-spacing: 0.05em;
}
.lip__list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.lip__head {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.lip__current {
  width: 4rem;
  height: 2.8rem;
  object-fit: cover;
  border-radius: var(--radius-sm);
  border: 1px solid var(--border);
  background: var(--surface);
}
.lip__none {
  width: 4rem;
  height: 2.8rem;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.72rem;
  opacity: 0.5;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
}
.lip__loc {
  font-size: 0.85rem;
  margin-right: auto;
}
.lip__ops {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.lip__file {
  display: none;
}
.lip__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(7rem, 1fr));
  gap: 0.8rem;
  list-style: none;
}
.lip__tile {
  position: relative;
  cursor: pointer;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
  transition: border-color 0.2s;
}
.lip__tile.is-picked {
  border-color: var(--pencil);
  box-shadow: 0 0 0 1px var(--pencil);
}
.lip__thumb {
  display: block;
  width: 100%;
  height: 5rem;
  object-fit: cover;
  background: var(--surface);
}
.lip__label {
  display: block;
  padding: 0.35rem 0.5rem;
  font-size: 0.78rem;
  opacity: 0.75;
}
.lip__badge {
  position: absolute;
  top: 0.3rem;
  right: 0.3rem;
  width: 1.3rem;
  height: 1.3rem;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: var(--pencil);
  color: var(--on-accent);
  font-size: 0.8rem;
}
</style>
