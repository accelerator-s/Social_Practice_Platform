<template>
  <BaseDialog class="feedback-dialog" :open="feedback.open" :title="$t('common.dialog.notice')" size="sm" @close="close(false)">
    <ul class="feedback-dialog__messages" role="alert">
      <li v-for="message in feedback.messages" :key="message">{{ message }}</li>
    </ul>
    <template #footer>
      <BaseButton v-if="feedback.confirmation" size="sm" @click="close(true)">{{ $t('common.dialog.confirm') }}</BaseButton>
      <BaseButton size="sm" :variant="feedback.confirmation ? 'outline' : 'solid'" @click="close(false)">{{ $t('common.dialog.close') }}</BaseButton>
    </template>
  </BaseDialog>
</template>

<script>
import BaseDialog from '../components/ui/BaseDialog.vue';
import BaseButton from '../components/ui/BaseButton.vue';
import { feedback, closeFeedback } from './index.js';

export default {
  name: 'FeedbackHost',
  components: { BaseDialog, BaseButton },
  data: () => ({ feedback }),
  methods: { close: closeFeedback },
};
</script>

<style scoped>
.feedback-dialog { z-index: 1000; }
.feedback-dialog__messages { display: grid; gap: 0.5rem; margin: 0; padding: 0; list-style: none; }
.feedback-dialog__messages li { position: relative; padding-left: 1.25rem; white-space: pre-line; line-height: 1.5; font-size: 0.95rem; }
.feedback-dialog__messages li::before { content: ''; position: absolute; left: 0; top: 0.45em; width: 0.45rem; height: 0.45rem; border-radius: 50%; background: var(--pencil); }
@media (max-width: 36rem) {
  .feedback-dialog__messages { gap: 0.4rem; }
  .feedback-dialog__messages li { padding-left: 1.1rem; font-size: 0.9rem; }
}
</style>
