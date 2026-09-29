<template>
  <div ref="root" class="time-picker">
    <button ref="trigger" :id="inputId || null" type="button" class="time-picker__trigger" :disabled="disabled" :aria-label="ariaLabel || null" aria-haspopup="dialog" :aria-expanded="open" @click="toggle">
      <span>{{ value || '—' }}</span><BaseIcon name="chevron-down" :size="16" />
    </button>
    <div v-if="open" ref="popup" class="time-picker__popup" :style="position" role="dialog" :aria-label="$t('common.timePicker.title')" @keydown.esc.stop.prevent="close(true)">
      <div class="time-picker__columns">
        <div v-for="part in parts" :key="part.key" class="time-picker__column">
          <p :id="`${uid}-${part.key}`">{{ $t(`common.timePicker.${part.key}`) }}</p>
          <div class="time-picker__list" role="listbox" :aria-labelledby="`${uid}-${part.key}`">
            <button v-for="n in part.count" :key="n" type="button" role="option" :aria-selected="draft[part.key] === n - 1" :tabindex="draft[part.key] === n - 1 ? 0 : -1" :data-part="part.key" :data-number="n - 1" @click="draft[part.key] = n - 1" @keydown="move($event, part, n - 1)">{{ pad(n - 1) }}</button>
          </div>
        </div>
      </div>
      <BaseButton size="sm" @click="confirm">{{ $t('common.timePicker.confirm') }}</BaseButton>
    </div>
  </div>
</template>
<script>
import BaseButton from '../BaseButton.vue';
import BaseIcon from '../BaseIcon.vue';
export default {
  name: 'BaseTimePicker',
  components: { BaseButton, BaseIcon },
  props: { value: { type: String, default: '' }, inputId: { type: String, default: '' }, ariaLabel: { type: String, default: '' }, disabled: Boolean },
  data() { return { open: false, draft: { hour: 0, minute: 0 }, position: {}, parts: [{ key: 'hour', count: 24 }, { key: 'minute', count: 60 }] }; },
  computed: { uid() { return `time-picker-${this._uid}`; } },
  watch: { disabled(value) { if (value) this.close(); } },
  beforeDestroy() { this.close(); this.$refs.popup?.remove(); },
  methods: {
    pad(n) { return String(n).padStart(2, '0'); },
    toggle() {
      if (this.open) return this.close();
      if (this.disabled) return;
      const [hour, minute] = (this.value || '00:00').split(':').map(Number);
      this.draft = { hour: Number.isInteger(hour) && hour >= 0 && hour < 24 ? hour : 0, minute: Number.isInteger(minute) && minute >= 0 && minute < 60 ? minute : 0 };
      this.position = { visibility: 'hidden' }; this.open = true;
      this.$nextTick(() => {
        if (!this.open) return;
        document.body.appendChild(this.$refs.popup); this.place();
        this.$nextTick(() => {
          if (!this.open) return;
          this.$refs.popup.querySelectorAll('[aria-selected="true"]').forEach(el => el.scrollIntoView({ block: 'nearest' }));
          this.$refs.popup.querySelector('[aria-selected="true"]').focus({ preventScroll: true });
        });
      });
      document.addEventListener('mousedown', this.outside);
      document.addEventListener('focusin', this.outside);
      window.addEventListener('resize', this.place);
      window.addEventListener('scroll', this.place, true);
      window.visualViewport?.addEventListener('resize', this.place);
    },
    place() {
      if (!this.open || !this.$refs.popup) return;
      const rect = this.$refs.trigger.getBoundingClientRect();
      const viewport = window.visualViewport;
      const left = (viewport?.offsetLeft || 0) + 12;
      const bottom = (viewport?.offsetTop || 0) + (viewport?.height || innerHeight) - 12;
      const navBottom = document.querySelector('.base-topbar')?.getBoundingClientRect().bottom || 0;
      const topEdge = Math.min(Math.max(viewport?.offsetTop || 0, navBottom) + 12, bottom - 1);
      const width = Math.min(224, (viewport?.width || innerWidth) - 24);
      const height = Math.min(300, Math.max(1, bottom - topEdge));
      const top = rect.bottom + 8 + height <= bottom ? rect.bottom + 8 : rect.top - height - 8;
      this.position = { left: `${Math.max(left, Math.min(rect.left, left + (viewport?.width || innerWidth) - 24 - width))}px`, top: `${Math.max(topEdge, Math.min(top, bottom - height))}px`, width: `${width}px`, height: `${height}px` };
    },
    outside(event) { if (!this.$refs.root?.contains(event.target) && !this.$refs.popup?.contains(event.target)) this.close(); },
    close(focus = false) {
      this.open = false;
      document.removeEventListener('mousedown', this.outside);
      document.removeEventListener('focusin', this.outside);
      window.removeEventListener('resize', this.place);
      window.removeEventListener('scroll', this.place, true);
      window.visualViewport?.removeEventListener('resize', this.place);
      if (focus) this.$refs.trigger?.focus();
    },
    move(event, part, n) {
      const keys = { ArrowUp: n - 1, ArrowDown: n + 1, Home: 0, End: part.count - 1 };
      if (!(event.key in keys)) return;
      event.preventDefault();
      const next = Math.max(0, Math.min(part.count - 1, keys[event.key]));
      this.draft[part.key] = next;
      this.$nextTick(() => this.$refs.popup?.querySelector(`[data-part="${part.key}"][data-number="${next}"]`)?.focus());
    },
    confirm() { this.$emit('input', `${this.pad(this.draft.hour)}:${this.pad(this.draft.minute)}`); this.close(true); },
  },
};
</script>
<style scoped>
.time-picker { min-width:0; }
.time-picker__trigger { display:flex; align-items:center; justify-content:space-between; gap:0.75rem; width:100%; height:2.25rem; padding:0.42rem 0.75rem; border:1px solid var(--border); border-radius:var(--radius-sm); background:var(--surface); color:var(--ink); font:inherit; font-size:0.875rem; font-variant-numeric:tabular-nums; cursor:pointer; }
.time-picker__trigger:disabled { background:var(--placeholder); color:var(--ink-secondary); cursor:default; }
.time-picker__popup { position:fixed; z-index:3000; display:flex; flex-direction:column; gap:0.75rem; padding:0.75rem; border:1px solid var(--border); border-radius:var(--radius-sm); background:var(--surface); color:var(--ink); box-shadow:0 0.5rem 1.5rem var(--shadow); overflow:auto; }
.time-picker__columns { display:grid; grid-template-columns:1fr 1fr; gap:0.75rem; flex:1; min-height:0; }
.time-picker__column { display:flex; flex-direction:column; min-height:0; }
.time-picker__column p { margin:0 0 0.5rem; text-align:center; font-size:0.8rem; color:var(--ink-secondary); }
.time-picker__list { overflow-y:auto; min-height:0; scrollbar-width:thin; }
.time-picker__list button { display:block; width:100%; min-height:2.25rem; border:0; border-radius:var(--radius-sm); background:transparent; color:var(--ink); font:inherit; font-size:0.9rem; font-variant-numeric:tabular-nums; cursor:pointer; }
.time-picker__list button:hover,.time-picker__list button[aria-selected="true"] { background:var(--accent-soft); color:var(--pencil); }
.time-picker__popup > .base-btn { align-self:flex-end; flex:none; }
.time-picker__trigger:focus-visible,.time-picker__list button:focus-visible { outline:2px solid var(--pencil); outline-offset:-2px; }
</style>
