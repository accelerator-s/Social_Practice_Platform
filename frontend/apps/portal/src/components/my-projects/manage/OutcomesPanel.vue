<template>
  <div class="outcomes">
    <h3 class="outcomes__title">{{ $t('portal.myProjectManage.tabOutcomes') }}</h3>
    <p v-if="categoriesError" role="alert" class="outcomes__hint">
      {{ $t('outcome.categoriesLoadFailed') }} <BaseButton variant="outline" size="sm" @click="loadCategories">{{ $t('outcome.retry') }}</BaseButton>
    </p>

    <OutcomeForm
      v-if="showForm"
      :key="`form-${formKey}`"
      :item="editingItem"
      :categories="categories"
      :categories-error="categoriesError"
      @submit="forward('submit', arguments)"
      @resubmit="forward('resubmit', arguments)"
      @done="onDone"
      @close="closeForm"
    />
    <p v-if="doneMessage && !showForm" class="outcomes__done" role="status">{{ doneMessage }}</p>

    <div v-if="outcomes.length" class="outcomes__summary">
      <span v-for="s in statusCounts" :key="s.status" :class="`is-${s.status}`">{{ $t(`outcome.count.${s.status}`, { n: s.n }) }}</span>
    </div>
    <BaseEmpty v-if="!outcomes.length" :text="$t('outcome.empty')" icon="image" />
    <section v-for="group in groups" :key="group.id" class="outcomes__group">
      <div class="outcomes__group-head">
        <h4>{{ group.category ? group.category.name : $t('outcome.uncategorized') }} <span>{{ group.items.length }}</span></h4>
        <p v-if="group.category && group.category.description" class="outcomes__hint">{{ group.category.description }}</p>
      </div>
      <ul class="outcomes__list">
        <li v-for="item in group.items" :key="item.id" class="outcomes__item" :class="{ 'is-rejected': item.status === 'rejected' }">
          <div class="outcomes__row">
            <img v-if="thumb(item) && !brokenThumbs.includes(item.id)" class="outcomes__thumb" :src="thumb(item)" alt="" @error="brokenThumbs.push(item.id)" />
            <span v-else class="outcomes__thumb outcomes__thumb--icon"><BaseIcon :name="typeIcon(item)" :size="20" /></span>
            <div class="outcomes__identity">
              <strong>{{ item.title }}</strong>
              <span class="outcomes__hint">{{ $t(`outcome.${item.type}`) }}<template v-if="item.originalFileName"> · {{ item.originalFileName }}</template><template v-if="item.fileSize"> · {{ formatSize(item.fileSize) }}</template></span>
              <p v-if="item.reviewNote" class="outcomes__error">{{ $t('outcome.rejectedNote', { note: item.reviewNote }) }}</p>
            </div>
            <StatusTag :status="item.status" />
            <div class="outcomes__item-actions">
              <BaseButton variant="outline" size="sm" :aria-expanded="previewId === item.id" @click="previewId = previewId === item.id ? null : item.id">{{ $t(previewId === item.id ? 'outcome.hide' : 'outcome.preview') }}</BaseButton>
              <BaseButton v-if="canManage && item.canResubmit" variant="outline" size="sm" @click="startEdit(item)">{{ $t('outcome.resubmit') }}</BaseButton>
              <BaseButton v-if="canManageCategories && moveTargets(item).length" variant="outline" size="sm" :aria-expanded="moveId === item.id" :disabled="categorySaving" @click="toggleMove(item.id)">{{ $t('outcome.move') }}</BaseButton>
            </div>
          </div>
          <div v-if="moveId === item.id" class="outcomes__move" role="group">
            <span class="outcomes__hint">{{ $t('outcome.moveTo') }}</span>
            <BaseButton v-for="option in moveTargets(item)" :key="option.value" variant="outline" size="sm" :disabled="categorySaving" @click="moveItem(item, option.value)">{{ option.label }}</BaseButton>
          </div>
          <div v-if="previewId === item.id" class="outcomes__preview">
            <OutcomeMedia :item="item" /><p v-if="item.description" class="outcomes__hint">{{ item.description }}</p>
          </div>
        </li>
      </ul>
    </section>
    <button v-if="canManage && !showForm" type="button" class="outcomes__add" @click="startCreate">
      <BaseIcon name="plus" :size="16" /> {{ $t('outcome.add') }}
    </button>

    <OutcomeCategoryManager
      v-if="canManageCategories"
      :categories="categories"
      :outcomes="outcomes"
      :saving="categorySaving"
      @save="saveCategory"
      @delete="deleteCategory"
    />
  </div>
</template>
<script>
import BaseButton from '@shared/components/ui/BaseButton.vue';
import BaseEmpty from '@shared/components/ui/BaseEmpty.vue';
import BaseIcon from '@shared/components/ui/BaseIcon.vue';
import OutcomeMedia from '@shared/components/OutcomeMedia.vue';
import { fetchOutcomeCategories, saveOutcomeCategory, deleteOutcomeCategory, assignOutcomeCategory } from '@shared/data/my-projects.js';
import { safeOutcomeUrl, groupOutcomes, OUTCOME_TYPE_ICONS } from '@shared/data/outcome-media.js';
import StatusTag from '../shell/StatusTag.vue';
import OutcomeForm from '../outcomes/OutcomeForm.vue';
import OutcomeCategoryManager from '../outcomes/OutcomeCategoryManager.vue';
export default {
  name: 'OutcomesPanel',
  components: { BaseButton, BaseEmpty, BaseIcon, OutcomeMedia, StatusTag, OutcomeForm, OutcomeCategoryManager },
  props: { outcomes: { type: Array, default: () => [] }, projectId: { type: [String, Number], required: true }, canManage: Boolean, canManageCategories: Boolean },
  data: () => ({ brokenThumbs: [], showForm: false, editingItem: null, formKey: 0, doneMessage: '', previewId: null, moveId: null, categories: [], categoriesError: false, categorySaving: false }),
  computed: {
    categoryOptions() { return [{ value: '', label: this.$t('outcome.uncategorized') }, ...this.categories.map(c => ({ value: c.id, label: c.name }))]; },
    groups() { return groupOutcomes(this.outcomes.map(item => ({ ...item, category: item.category && (this.categories.find(c => c.id === item.category.id) || item.category) }))); },
    statusCounts() { return ['pending', 'approved', 'rejected'].map(status => ({ status, n: this.outcomes.filter(o => o.status === status).length })).filter(s => s.n); },
  },
  watch: { projectId() { this.closeForm(); this.doneMessage = ''; this.previewId = null; this.moveId = null; this.loadCategories(); } },
  created() { this.loadCategories(); },
  methods: {
    thumb(item) { return safeOutcomeUrl(item.cover); },
    typeIcon(item) { return OUTCOME_TYPE_ICONS[item.type] || 'article'; },
    forward(event, args) { this.$emit(event, ...args); },
    startCreate() { this.editingItem = null; this.formKey += 1; this.doneMessage = ''; this.showForm = true; },
    startEdit(item) { this.editingItem = item; this.formKey += 1; this.doneMessage = ''; this.showForm = true; this.$nextTick(() => this.$el.scrollIntoView({ behavior: 'smooth', block: 'start' })); },
    closeForm() { this.showForm = false; this.editingItem = null; },
    onDone(n) { this.doneMessage = this.$t('outcome.submittedN', { n }); this.closeForm(); },
    // 移动目标排除成果当前所在的分组，空分组也能作为目标。
    moveTargets(item) { const current = item.category ? item.category.id : ''; return this.categoryOptions.filter(option => option.value !== current); },
    toggleMove(id) { if (this.categorySaving) return; this.moveId = this.moveId === id ? null : id; },
    moveItem(item, categoryId) { this.moveId = null; this.assignCategory(item, categoryId); },
    async loadCategories() {
      const id = this.projectId;
      this.categoriesError = false;
      try { const list = await fetchOutcomeCategories(id); if (id === this.projectId) this.categories = list; }
      catch { if (id === this.projectId) this.categoriesError = true; }
    },
    async saveCategory(form, done) {
      if (this.categorySaving) return;
      this.categorySaving = true;
      try {
        const category = await saveOutcomeCategory(this.projectId, form);
        const index = this.categories.findIndex(c => c.id === category.id);
        if (index < 0) this.categories.push(category); else this.$set(this.categories, index, category);
        this.categoriesError = false;
        done();
      } catch (error) { this.$notify(error.message); }
      finally { this.categorySaving = false; }
    },
    async deleteCategory(category) {
      if (this.categorySaving) return;
      const n = this.outcomes.filter(o => o.category && o.category.id === category.id).length;
      if (!await this.$confirm(this.$t(n ? 'outcome.deleteConfirmCount' : 'outcome.deleteConfirmEmpty', { name: category.name, n }))) return;
      this.categorySaving = true;
      try {
        await deleteOutcomeCategory(this.projectId, category.id);
        this.categories = this.categories.filter(c => c.id !== category.id);
        this.$emit('category-deleted', category.id);
      } catch (error) { this.$notify(error.message); }
      finally { this.categorySaving = false; }
    },
    async assignCategory(item, categoryId) {
      if (this.categorySaving) return;
      this.categorySaving = true;
      try { this.$emit('updated', await assignOutcomeCategory(this.projectId, item.id, categoryId)); }
      catch (error) { this.$notify(error.message); }
      finally { this.categorySaving = false; }
    },
    formatSize(bytes) { return bytes < 1024 * 1024 ? `${Math.max(1, Math.round(bytes / 1024))} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`; },
  },
};
</script>
<style scoped>
.outcomes__title { margin: 0 0 0.875rem; font-size: 1.05rem; line-height: 1.5; font-weight: 600; color: var(--ink); }
.outcomes__hint { font-size: .82rem; color: var(--ink-secondary); line-height: 1.65; white-space: pre-wrap; overflow-wrap: anywhere; }
.outcomes__group { margin: 1.4rem 0; }
.outcomes__group-head { margin-bottom: .6rem; }
.outcomes__group-head h4 { margin: 0; font-size: .95rem; font-weight: 600; }
.outcomes__group-head h4 span { font-size: .8rem; font-weight: 400; color: var(--ink-secondary); margin-left: .5rem; }
.outcomes__group-head .outcomes__hint { margin-top: .2rem; }
.outcomes__list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius-sm); overflow: hidden; }
.outcomes__item { display: flex; flex-direction: column; gap: .7rem; padding: .8rem 1rem; }
.outcomes__item + .outcomes__item { border-top: 1px solid var(--border); }
.outcomes__row { display: flex; align-items: center; gap: .8rem; flex-wrap: wrap; }
.outcomes__identity { display: flex; min-width: 10rem; flex: 1; flex-direction: column; gap: .15rem; overflow-wrap: anywhere; }
.outcomes__identity strong { font-size: .95rem; font-weight: 600; line-height: 1.5; }
.outcomes__item-actions { display: flex; align-items: center; gap: .6rem; flex-wrap: wrap; }
.outcomes__move { display: flex; align-items: center; gap: .5rem; flex-wrap: wrap; padding: .6rem .7rem; background: var(--accent-soft); border-radius: var(--radius-sm); }
.outcomes__preview { padding-top: .9rem; border-top: 1px solid var(--border); }
.outcomes__error { font-size: .82rem; color: var(--danger); }
.outcomes__item.is-rejected { background: color-mix(in srgb, var(--danger) 5%, var(--surface)); }
.outcomes__thumb { flex: none; width: 3rem; height: 3rem; border-radius: 6px; object-fit: cover; }
.outcomes__thumb--icon { display: inline-flex; align-items: center; justify-content: center; background: var(--accent-soft); color: var(--pencil); }
.outcomes__done { margin-bottom: .8rem; padding: .55rem .8rem; border-radius: var(--radius-sm); background: var(--accent-soft); color: var(--pencil); font-size: .85rem; }
.outcomes__summary { display: flex; flex-wrap: wrap; gap: .5rem; margin-bottom: .4rem; font-size: .8rem; color: var(--ink-secondary); }
.outcomes__summary span { padding: .15rem .6rem; border: 1px solid var(--border); border-radius: 999px; }
.outcomes__summary .is-rejected { border-color: var(--danger); color: var(--danger); }
.outcomes__summary .is-approved { border-color: var(--pencil); color: var(--pencil); }
.outcomes__add { display: flex; align-items: center; justify-content: center; gap: .5rem; width: 100%; min-height: 2.7rem; margin-top: .7rem; padding: .42rem 1rem; border: 1px dashed var(--border); border-radius: 6px; background: transparent; color: var(--ink-secondary); font: inherit; font-size: .875rem; cursor: pointer; transition: background .2s, border-color .2s, color .2s; }
.outcomes__add:hover { color: var(--pencil); border-color: var(--pencil); background: var(--accent-soft); }
.outcomes__add:focus-visible { outline: 2px solid var(--pencil); outline-offset: 3px; }
</style>
