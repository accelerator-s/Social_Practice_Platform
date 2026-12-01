import FeedbackHost from './FeedbackHost.vue';
import { notify, confirmFeedback } from './index.js';

export default {
  install(Vue, { i18n }) {
    Vue.prototype.$notify = notify;
    Vue.prototype.$confirm = confirmFeedback;
    document.addEventListener('invalid', event => {
      const input = event.target;
      if (!input.validationMessage) return;
      event.preventDefault();
      const label = Array.from(input.labels || []).map(item => item.textContent.trim()).join(' ');
      notify(label ? `${label}: ${input.validationMessage}` : input.validationMessage);
    }, true);
    // Mount beside the application so page clipping and stacking cannot hide feedback.
    const host = document.createElement('div');
    document.body.appendChild(host);
    new Vue({ i18n, render: h => h(FeedbackHost) }).$mount(host);
  },
};
