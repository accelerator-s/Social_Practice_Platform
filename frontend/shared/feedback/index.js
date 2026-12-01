import Vue from 'vue';

export const feedback = Vue.observable({ open: false, messages: [], confirmation: false });
const queue = [];
let current = null;
let closing = false;

function messagesFrom(value) {
  if (typeof value === 'string') return value.trim() ? [value] : [];
  if (Array.isArray(value)) return value.flatMap(messagesFrom);
  if (value && typeof value === 'object') return Object.values(value).flatMap(messagesFrom);
  return [];
}

function showNext() {
  if (feedback.open || closing || !queue.length) return;
  current = queue.shift();
  feedback.messages = current.messages;
  feedback.confirmation = !!current.resolve;
  feedback.open = true;
}

// Return the original value so validation state and control flow stay unchanged.
export function notify(value) {
  const messages = messagesFrom(value);
  if (!messages.length) return value;
  if (feedback.open && !feedback.confirmation) {
    feedback.messages = [...new Set([...feedback.messages, ...messages])];
  } else {
    const pending = queue.find(item => !item.resolve);
    if (pending) pending.messages = [...new Set([...pending.messages, ...messages])];
    else queue.push({ messages: [...new Set(messages)] });
    showNext();
  }
  return value;
}

export function confirmFeedback(message) {
  return new Promise(resolve => {
    queue.push({ messages: messagesFrom(message), resolve });
    showNext();
  });
}

export function closeFeedback(accepted = false) {
  if (!feedback.open) return;
  feedback.open = false;
  closing = true;
  if (current && current.resolve) current.resolve(accepted === true);
  current = null;
  // Let the dialog finish restoring focus before opening another one.
  setTimeout(() => { closing = false; showNext(); }, 260);
}
