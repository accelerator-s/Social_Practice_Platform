<!-- 成果分类管理：列表样式与上方成果列表一致，编辑和新建都在原位展开，不遮住其他分类。 -->
<template>
  <section class="cat-manager">
    <header class="cat-manager__head">
      <h4>{{ $t('outcome.manageCategories') }}</h4>
    </header>

    <ul v-if="categories.length || editingId === 'new'" class="cat-manager__list">
      <li v-for="category in categories" :key="category.id" class="cat-manager__item" :class="{ 'is-editing': editingId === category.id }">
        <form v-if="editingId === category.id" class="cat-manager__form" @submit.prevent="submit">
          <CategoryFields v-model="draft" :disabled="saving" :name-missing="nameMissing" @input="nameMissing = false" />
          <div class="cat-manager__form-actions">
            <BaseButton type="submit" size="sm" :loading="saving">{{ $t('outcome.save') }}</BaseButton>
            <BaseButton variant="outline" size="sm" :disabled="saving" @click="cancel">{{ $t('outcome.cancel') }}</BaseButton>
          </div>
        </form>
        <template v-else>
          <span class="cat-manager__count" :title="$t('outcome.categoryCount', { n: countOf(category) })">{{ countOf(category) }}</span>
          <div class="cat-manager__text">
            <strong>{{ category.name }}</strong>
            <p v-if="category.description">{{ category.description }}</p>
            <p v-else class="is-muted">{{ $t('outcome.categoryNoDescription') }}</p>
          </div>
          <div class="cat-manager__actions">
            <BaseButton size="sm" variant="outline" :disabled="busy" @click="startEdit(category)">{{ $t('outcome.edit') }}</BaseButton>
            <BaseButton size="sm" variant="outline" tone="danger" :disabled="busy" @click="$emit('delete', category)">{{ $t('outcome.deleteCategory') }}</BaseButton>
          </div>
        </template>
      </li>
      <li v-if="editingId === 'new'" class="cat-manager__item is-editing">
        <form class="cat-manager__form" @submit.prevent="submit">
          <CategoryFields v-model="draft" :disabled="saving" :name-missing="nameMissing" autofocus @input="nameMissing = false" />
          <div class="cat-manager__form-actions">
            <BaseButton type="submit" size="sm" :loading="saving">{{ $t('outcome.save') }}</BaseButton>
            <BaseButton variant="outline" size="sm" :disabled="saving" @click="cancel">{{ $t('outcome.cancel') }}</BaseButton>
          </div>
        </form>
      </li>
    </ul>

    <button v-if="editingId !== 'new'" type="button" class="cat-manager__add" :class="{ 'is-empty': !categories.length }" :disabled="busy" @click="startCreate">
      <BaseIcon name="plus" :size="16" />
      <span>{{ $t('outcome.newCategory') }}</span>
      <small v-if="!categories.length">{{ $t('outcome.categoryEmpty') }}</small>
    </button>
  </section>
</template>

<script>
import BaseButton from '@shared/components/ui/BaseButton.vue';
import BaseIcon from '@shared/components/ui/BaseIcon.vue';
import CategoryFields from './OutcomeCategoryFields.vue';

export default {
  name: 'OutcomeCategoryManager',
  components: { BaseButton, BaseIcon, CategoryFields },
  props: {
    categories: { type: Array, default: () => [] },
    outcomes: { type: Array, default: () => [] },
    saving: { type: Boolean, default: false },
  },
  data: () => ({ editingId: null, nameMissing: false, draft: { name: '', description: '' } }),
  computed: {
    busy() { return this.saving || this.editingId !== null; },
  },
  methods: {
    countOf(category) { return this.outcomes.filter(o => o.category && o.category.id === category.id).length; },
    startCreate() { this.nameMissing = false; this.draft = { name: '', description: '' }; this.editingId = 'new'; },
    startEdit(category) { this.nameMissing = false; this.draft = { ...category }; this.editingId = category.id; },
    cancel() { this.editingId = null; },
    submit() {
      if (!this.draft.name.trim()) { this.nameMissing = true; return; }
      // 父组件保存成功后调用 done 收起表单，失败时保留已填内容。
      this.$emit('save', { ...this.draft }, () => { this.editingId = null; });
    },
  },
};
</script>

<style scoped>
.cat-manager { margin-top: 2rem; padding-top: 1.4rem; border-top: 1px solid var(--border); }
.cat-manager__head { margin-bottom: .75rem; }
.cat-manager__head h4 { margin: 0; font-size: 1.05rem; line-height: 1.5; font-weight: 600; color: var(--ink); }
.cat-manager__head p { margin-top: .2rem; font-size: .82rem; line-height: 1.6; color: var(--ink-secondary); }
.cat-manager__list {
  list-style: none;
  margin: 0;
  padding: 0;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
}
.cat-manager__item { display: flex; align-items: center; gap: .8rem; padding: .8rem 1rem; }
.cat-manager__item + .cat-manager__item { border-top: 1px solid var(--border); }
.cat-manager__item.is-editing { background: var(--paper); }
.cat-manager__count {
  flex: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 3rem;
  height: 3rem;
  border-radius: 6px;
  background: var(--accent-soft);
  color: var(--pencil);
  font-size: 1.05rem;
  font-weight: 600;
}
.cat-manager__text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: .15rem; }
.cat-manager__text strong { font-size: .95rem; font-weight: 600; line-height: 1.5; color: var(--ink); overflow-wrap: anywhere; }
.cat-manager__text p { font-size: .82rem; line-height: 1.6; color: var(--ink-secondary); overflow-wrap: anywhere; }
.cat-manager__text p.is-muted { opacity: .7; }
.cat-manager__actions { display: flex; align-items: center; gap: .6rem; flex-wrap: wrap; }
.cat-manager__form { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: .8rem; }
.cat-manager__form-actions { display: flex; gap: .6rem; }
.cat-manager__add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: .5rem;
  width: 100%;
  min-height: 2.7rem;
  margin-top: .7rem;
  padding: .42rem 1rem;
  border: 1px dashed var(--border);
  border-radius: 6px;
  background: transparent;
  color: var(--ink-secondary);
  font: inherit;
  font-size: .875rem;
  cursor: pointer;
  transition: background .2s, border-color .2s, color .2s;
}
.cat-manager__add.is-empty { flex-direction: column; gap: .25rem; min-height: 5.5rem; margin-top: 0; }
.cat-manager__add small { font-size: .78rem; opacity: .8; }
.cat-manager__add:hover:not(:disabled) { color: var(--pencil); border-color: var(--pencil); background: var(--accent-soft); }
.cat-manager__add:focus-visible { outline: 2px solid var(--pencil); outline-offset: 3px; }
.cat-manager__add:disabled { cursor: not-allowed; opacity: .55; }
@media (max-width: 40rem) {
  .cat-manager__item { flex-wrap: wrap; }
  .cat-manager__actions { width: 100%; padding-left: 3.8rem; }
}
</style>
