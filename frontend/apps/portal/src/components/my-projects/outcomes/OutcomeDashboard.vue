<template>
  <section class="stats" :aria-label="$t('outcome.board.title')">
    <header>
      <h4>{{ $t('outcome.board.title') }}</h4>
      <button type="button" class="toggle" :aria-expanded="expanded" @click="expanded = !expanded">
        {{ $t(expanded ? 'outcome.board.fold' : 'outcome.board.expand') }}
      </button>
    </header>
    <template v-if="expanded">
      <p v-if="failed" role="alert">{{ $t('outcome.board.failed') }}
        <button class="toggle" type="button" @click="load">{{ $t('outcome.retry') }}</button>
      </p>
      <p v-else-if="!data" role="status">{{ $t('portal.common.loading') }}</p>
      <template v-else>
        <div class="figures">
          <button v-for="s in states" :key="s" type="button" :aria-pressed="status === s"
            @click="$emit('filter', status === s ? '' : s)">
            <span>{{ $t('outcome.state.' + s) }}</span><strong>{{ data[s] }}</strong>
          </button>
          <div><span>{{ $t('outcome.board.rate') }}</span><strong>{{ rate }}</strong></div>
          <div><span>{{ $t('outcome.board.storage') }}</span><strong>{{ size }}</strong></div>
        </div>
        <div v-if="data.total" class="charts">
          <section>
            <h5>{{ $t('outcome.board.types') }}</h5>
            <div class="mix">
              <div class="ring" :style="{ background: gradient }">
                <div><b>{{ data.total }}</b>{{ $t('outcome.board.total') }}</div>
              </div>
              <div class="legend">
                <div v-for="(slice, i) in slices" :key="slice.key">
                  <i :style="{ background: colors[i] }"></i>
                  <span>{{ $t('outcome.' + slice.key) }}</span><b>{{ slice.count }}</b>
                </div>
              </div>
            </div>
          </section>
          <section>
            <h5>{{ $t('outcome.board.contributions') }}</h5>
            <div class="authors">
              <div v-for="author in data.authors" :key="author.id" class="author">
                <span>{{ author.name || $t('outcome.unknownAuthor') }}</span>
                <div><i :style="{width: 100 * author.count / data.authors[0].count + '%'}"></i></div>
                <b>{{ author.count }}</b>
              </div>
            </div>
          </section>
          <section class="trend">
            <header>
              <h5>{{ $t('outcome.board.trend') }} · {{ $t('outcome.board.times', { n: submissions }) }}</h5>
              <BaseSelect
                class="trend__days"
                :value="days"
                :options="dayOptions"
                :aria-label="$t('outcome.board.trend')"
                @input="changeDays"
              />
            </header>
            <div class="bars" @mouseleave="hover = null">
              <button v-for="([date, count], i) in series" :key="date" type="button"
                :aria-label="date + ' ' + $t('outcome.board.times', { n: count })"
                @focus="hover = i" @blur="hover = null" @mouseenter="hover = i" @click="hover = i">
                <span v-if="days < 30 && count">{{ count }}</span>
                <i :style="{ height: (count ? count / peak * 75 : 2) + '%' }"></i>
              </button>
            </div>
            <footer><span>{{ series[0][0].slice(5) }}</span>
              <span v-if="hover !== null && series[hover]">{{ series[hover][0] }} · {{ $t('outcome.board.times', { n: series[hover][1] }) }}</span>
              <span>{{ series[series.length - 1][0].slice(5) }}</span>
            </footer>
          </section>
        </div>
        <p>{{ $t('outcome.board.note') }}</p>
      </template>
    </template>
  </section>
</template>
<script>
import { http, apiPath } from '@shared/data/http-client.js';
import BaseSelect from '@shared/components/ui/form/BaseSelect.vue';

export default {
  name: 'OutcomeDashboard',
  components: { BaseSelect },
  props: { projectId: [String, Number], status: String, refreshKey: String },
  data: () => ({
    expanded: true, data: null, failed: false, days: 14, hover: null, request: 0,
    states: ['approved', 'pending', 'rejected'],
    colors: ['#31816c', '#d39149', '#587eb0', '#9570ab', '#c35c62'],
  }),
  computed: {
    rate() {
      const n = this.data.approved + this.data.rejected;
      return n ? Number((100 * this.data.approved / n).toFixed(1)) + '%' : '—';
    },
    size() {
      const n = this.data.fileBytes;
      if (n < 1024) return n + ' B';
      return n < 1048576 ? (n / 1024).toFixed(1) + ' KB' : (n / 1048576).toFixed(1) + ' MB';
    },
    slices() { return Object.entries(this.data.types).map(([key, count]) => ({ key, count })); },
    gradient() {
      let end = 0;
      const stops = this.slices.map(({ count }, i) => {
        const start = end;
        end += count / this.data.total * 100;
        return this.colors[i] + ' ' + start + '% ' + end + '%';
      });
      return 'conic-gradient(' + stops.join(',') + ')';
    },
    series() { return Object.entries(this.data.trend).sort(([a], [b]) => a.localeCompare(b)).slice(-this.days); },
    submissions() { return this.series.reduce((sum, [, n]) => sum + n, 0); },
    peak() { return Math.max(1, ...this.series.map(([, n]) => n)); },
    dayOptions() {
      return [7, 14, 30].map((n) => ({ value: n, label: this.$t('outcome.board.days', { n }) }));
    },
  },
  watch: { refreshKey: 'load' },
  created() { this.load(); },
  methods: {
    changeDays(days) {
      this.days = days;
      this.hover = null;
    },
    async load() {
      const request = ++this.request;
      this.failed = false;
      try {
        const stats = await http(apiPath('/workspace/projects/' + encodeURIComponent(this.projectId) + '/outcomes/stats'));
        if (request === this.request) this.data = stats;
      } catch { if (request === this.request) this.failed = true; }
    },
  },
};
</script>
<style scoped>
.stats { margin-bottom: 1.2rem; color: var(--ink); font-variant-numeric: tabular-nums; }
header, footer { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: .4rem; }
h4, h5 { margin: 0; font-weight: 600; font-size: .95rem; }
h5 { font-size: .88rem; }
button { font: inherit; cursor: pointer; color: inherit; border: 0; background: transparent; }
.toggle { font-size: .82rem; color: var(--pencil); padding: .3rem; background: var(--surface); }
.figures, .charts { display: grid; gap: .7rem; margin-top: .7rem; grid-template-columns: repeat(5, minmax(0, 1fr)); }
.figures > *, .charts > section { min-width: 0; padding: 1rem; border-radius: var(--radius-sm); border: 1px solid var(--border); background: var(--surface); text-align: left; }
.figures button:hover, .figures button[aria-pressed=true] { border-color: var(--pencil); background: var(--accent-soft); }
.figures span, p, footer { font-size: .8rem; color: var(--ink-secondary); }
.figures strong { display: block; margin-top: .4rem; font-size: clamp(1rem, 2vw, 1.4rem); overflow-wrap: anywhere; }
.charts { grid-template-columns: repeat(2,minmax(0, 1fr)); }
.mix { display: flex; gap: 1rem; align-items: center; margin-top: .7rem; }
.ring { flex: none; width: min(39%, 7.7rem); aspect-ratio: 1; border-radius: 50%; padding: 8px; box-sizing: border-box; }
.ring div { display: flex; flex-direction: column; align-items: center; justify-content: center; background: var(--surface); border-radius: 50%; height: 100%; font-size: .76rem; }
.ring b { font-size: 1.4rem; }
.legend { flex: 1; min-width: 0; }
.legend div, .author { display: flex; align-items: center; gap: .5rem; margin: .36rem 0; font-size: .8rem; }
.legend i { width: .6rem; height: .6rem; flex: none; border-radius: 50%; }
.legend b { margin-left: auto; }
.authors { max-height: 10rem; overflow: auto; margin-top: .8rem; }
.author { margin: .6rem 0; }
.author span { width: 32%; overflow-wrap: anywhere; }
.author div { flex: 1; background: var(--border); border-radius: 5px; }
.author i { display: block; background: #31816c; height: .5rem; border-radius: 5px; }
.trend { grid-column: 1 / -1; }
.trend__days { flex: none; width: 9.5rem; }
.bars { height: 7rem; display: flex; border-bottom: 1px solid var(--border); }
.bars button { display: flex; flex-direction: column; align-items: center; justify-content: flex-end; flex: 1; min-width: 0; padding: 0; font-size: .72rem; }
.bars i { background: #31816c; width: min(63%, 2rem); border-radius: 4px 4px 0 0; margin-top: .2rem; }
.bars button:hover i, .bars button:focus i { background: #d39149; }
footer, p { margin: .55rem 0 0; line-height: 1.65; }
@media(max-width: 850px) { .charts { grid-template-columns: 1fr; } .figures { grid-template-columns: repeat(3,minmax(0,1fr)); } }
@media(max-width: 500px) { .figures > *, .charts > section { padding: .6rem; } .figures,.charts { gap: .38rem; } .figures > :last-child { grid-column: span 2; } }
</style>
