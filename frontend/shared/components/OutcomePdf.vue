<template>
  <section class="outcome-pdf" :aria-label="title">
    <div class="outcome-pdf__toolbar">
      <BaseButton variant="outline" size="sm" :disabled="busy || pageNumber <= 1" @click="turn(-1)">{{ $t('outcome.previousPage') }}</BaseButton>
      <span aria-live="polite">{{ pageNumber }} / {{ pageCount || '—' }}</span>
      <BaseButton variant="outline" size="sm" :disabled="busy || pageNumber >= pageCount" @click="turn(1)">{{ $t('outcome.nextPage') }}</BaseButton>
      <BaseButton variant="outline" size="sm" :disabled="busy || !pageCount || zoom <= .5" :aria-label="$t('outcome.zoomOut')" @click="scale(-.25)">−</BaseButton>
      <span>{{ Math.round(zoom * 100) }}%</span>
      <BaseButton variant="outline" size="sm" :disabled="busy || !pageCount || zoom >= 2" :aria-label="$t('outcome.zoomIn')" @click="scale(.25)">+</BaseButton>
    </div>
    <p v-if="error" role="alert">{{ $t('outcome.pdfHint') }}</p>
    <p v-else-if="busy" role="status">{{ $t('portal.common.loading') }}</p>
    <div v-show="!error" ref="viewport" class="outcome-pdf__viewport">
      <canvas ref="canvas" :aria-label="title + ' — ' + pageNumber" role="img"></canvas>
    </div>
  </section>
</template>
<script>
import BaseButton from './ui/BaseButton.vue';
import workerUrl from 'pdfjs-dist/build/pdf.worker.min.mjs?url';
export default {
  name: 'OutcomePdf', components: { BaseButton },
  props: { url: { type: String, required: true }, title: { type: String, default: '' } },
  data: () => ({ pageNumber: 1, pageCount: 0, zoom: 1, busy: false, error: false }),
  // PDF.js objects must remain outside Vue 2's reactive observer.
  created() { this.pdfDocument = null; this.loadingTask = null; this.renderTask = null; this.generation = 0; },
  mounted() { this.load(); },
  watch: { url() { this.load(); } },
  beforeDestroy() { this.generation++; this.dispose(); },
  methods: {
    dispose() {
      if (this.renderTask) this.renderTask.cancel();
      if (this.loadingTask) this.loadingTask.destroy();
      this.renderTask = null; this.loadingTask = null; this.pdfDocument = null;
    },
    async load() {
      const generation = ++this.generation;
      this.dispose(); this.busy = true; this.error = false; this.pageCount = 0; this.pageNumber = 1; this.zoom = 1;
      try {
        const pdfjs = await import('pdfjs-dist/build/pdf.mjs');
        if (generation !== this.generation) return;
        pdfjs.GlobalWorkerOptions.workerSrc = workerUrl;
        this.loadingTask = pdfjs.getDocument({ url: this.url, withCredentials: true, isEvalSupported: false,
          enableXfa: false, disableAutoFetch: true, disableStream: true, maxImageSize: 16000000 });
        const document = await this.loadingTask.promise;
        if (generation !== this.generation) { document.destroy(); return; }
        this.pdfDocument = document; this.pageCount = document.numPages;
        await this.renderPage(generation);
      } catch { if (generation === this.generation) this.error = true; }
      finally { if (generation === this.generation) this.busy = false; }
    },
    async renderPage(generation = this.generation) {
      this.busy = true;
      try {
        const page = await this.pdfDocument.getPage(this.pageNumber);
        if (generation !== this.generation) return;
        const natural = page.getViewport({ scale: 1 });
        const width = Math.max(240, this.$refs.viewport.clientWidth - 24);
        const density = Math.min(window.devicePixelRatio || 1, 2);
        let scale = width / natural.width * this.zoom * density;
        scale = Math.min(scale, Math.sqrt(8000000 / (natural.width * natural.height)), 8192 / natural.width, 8192 / natural.height);
        const viewport = page.getViewport({ scale });
        const canvas = this.$refs.canvas;
        canvas.width = Math.ceil(viewport.width); canvas.height = Math.ceil(viewport.height);
        canvas.style.width = `${viewport.width / density}px`; canvas.style.height = `${viewport.height / density}px`;
        this.renderTask = page.render({ canvasContext: canvas.getContext('2d'), viewport });
        await this.renderTask.promise;
      } catch { if (generation === this.generation) this.error = true; }
      finally { if (generation === this.generation) this.busy = false; }
    },
    turn(direction) { if (this.busy) return; this.pageNumber += direction; this.renderPage(); },
    scale(delta) { if (this.busy) return; this.zoom += delta; this.renderPage(); },
  },
};
</script>
<style scoped>
.outcome-pdf { border: 1px solid var(--border); border-radius: var(--radius-sm); overflow: hidden; }
.outcome-pdf__toolbar { display: flex; align-items: center; justify-content: center; flex-wrap: wrap; gap: .5rem; padding: .7rem; background: var(--surface); font-size: .85rem; }
.outcome-pdf__viewport { overflow: auto; max-height: 75vh; padding: .75rem; background: var(--placeholder); }
.outcome-pdf canvas { display: block; margin: 0 auto; background: white; }
.outcome-pdf p { padding: .75rem; color: var(--ink-secondary); font-size: .85rem; }
</style>
