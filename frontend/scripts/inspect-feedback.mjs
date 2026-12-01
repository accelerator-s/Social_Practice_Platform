// Run with all four Vite dev servers: node scripts/inspect-feedback.mjs
// API requests use fixtures and never reach the backend.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
const browser = await chromium.launch({ headless: true });
const errors = [];
async function setup(port, componentPath) {
  const page = await browser.newPage();
  page.on('pageerror', e => errors.push(e.message));
  await page.route('**/api/**', r => r.fulfill({ contentType: 'application/json', body: '[]' }));
  await page.route('**/__feedback_check', r => r.fulfill({ contentType: 'text/html', body: '<html><body><button id="trigger">Trigger</button><div id="fixture"></div></body></html>' }));
  await page.goto(`http://localhost:${port}/__feedback_check`);
  await page.evaluate(async path => {
    const entry = await (await fetch('/src/main.js')).text();
    const load = async name => (await import(entry.match(new RegExp(`import ${name} from "([^"]+)"`))[1])).default;
    const Vue = await load('Vue'), i18n = await load('i18n');
    Vue.use(await load('feedbackPlugin'), { i18n });
    window.fixtureVue = Vue;
    if (!path) return;
    const { default: Component } = await import(path);
    window.fixture = new Vue({ i18n, data: () => ({ open: true }), render(h) {
      return h(Component, { ref: 'target', props: { open: this.open, projectId: 'feedback-test', canManage: true,
        schedule: [{ date: '2026-09-25', endDate: '2026-09-25' }],
        activities: [{ id: 'a', title: '测试活动', date: '2026-09-25', place: '长沙', enrolled: 0, policy: { mode: 'optional', startTime: '09:00' } }],
      }, on: { 'update:open': value => { this.open = value; } } });
    } }).$mount('#fixture');
  }, componentPath);
  return page;
}
async function visible(page, text) {
  const dialog = page.locator('.feedback-dialog [role="dialog"]');
  await dialog.waitFor({ state: 'visible' });
  assert((await dialog.innerText()).includes(text));
  assert.equal(await page.locator('.feedback-dialog').evaluate(el => el.parentElement === document.body), true);
}
async function close(page) {
  await page.locator('.feedback-dialog').getByRole('button', { name: '关闭', exact: true }).last().click();
  await page.locator('.feedback-dialog').waitFor({ state: 'detached' });
}
try {
  for (const port of [5173, 5174, 5175, 5176]) {
    const page = await setup(port);
    await page.locator('#trigger').focus();
    await page.evaluate(() => { fixtureVue.prototype.$notify(['第一条', '第一条', '第二条']); });
    await visible(page, '第二条');
    assert.equal(await page.locator('.feedback-dialog__messages li').count(), 2);
    await close(page);
    assert.equal(await page.locator('#trigger').evaluate(el => el === document.activeElement), true);
    await page.evaluate(() => { window.confirmed = null; fixtureVue.prototype.$confirm('确认操作').then(v => { window.confirmed = v; }); });
    await visible(page, '确认操作'); await close(page);
    assert.equal(await page.evaluate(() => window.confirmed), false);
    await page.evaluate(() => { fixtureVue.prototype.$confirm('确认操作').then(v => { window.confirmed = v; }); });
    await visible(page, '确认操作');
    await page.locator('.feedback-dialog').getByRole('button', { name: '确认', exact: true }).click();
    assert.equal(await page.evaluate(() => window.confirmed), true);
    await page.close();
  }
  const native = await setup(5173);
  await native.evaluate(() => {
    document.querySelector('#fixture').innerHTML = '<form><label for="required-field">必填项</label><input id="required-field" required><button type="submit">Submit</button></form>';
  });
  await native.locator('button[type="submit"]').click();
  await visible(native, '必填项'); await close(native); await native.close();

  const nested = await setup(5173);
  await nested.evaluate(async () => {
    const entry = await (await fetch('/src/main.js')).text();
    const base = entry.match(/import feedbackPlugin from "([^"]+)"/)[1].split('/feedback/')[0];
    const { default: Dialog } = await import(base + '/components/ui/BaseDialog.vue');
    const { default: i18n } = await import(entry.match(/import i18n from "([^"]+)"/)[1]);
    window.nestedFixture = new fixtureVue({ i18n, data: () => ({ open: false }), render(h) {
      return h(Dialog, { props: { open: this.open, title: '原有弹窗' }, on: { close: () => { this.open = false; } } }, [
        h('button', { attrs: { id: 'nested-save' }, on: { click: () => this.$notify('嵌套错误') } }, 'Save'),
      ]);
    } }).$mount('#fixture');
    nestedFixture.open = true;
  });
  await nested.locator('#nested-save').click(); await visible(nested, '嵌套错误'); await close(nested);
  assert.equal(await nested.locator('#nested-save').evaluate(el => el === document.activeElement && !el.closest('[inert]')), true);
  await nested.locator('#nested-save').click(); await visible(nested, '嵌套错误'); await close(nested);
  await nested.close();
  const group = await setup(5173, '/src/components/my-projects/manage/ActivitySelectionGroups.vue');
  const save = group.locator('button[type="submit"]');
  await save.click(); await visible(group, '请选择选报截止时间'); await close(group);
  await save.click(); await visible(group, '请填写分组名称'); await close(group);
  await group.evaluate(() => { const f = fixture.$refs.target.form; f.group = '测试组'; f.activityIds = ['a']; f.registrationDeadline = '2026-09-25T09:01'; });
  assert.equal(await group.locator('.feedback-dialog').count(), 0);
  await save.click(); await visible(group, '不晚于组内最早一项活动'); await close(group);
  await group.route('**/api/**/activity-selection-group', r => r.fulfill({ status: 400, contentType: 'application/json', body: JSON.stringify({ message: '接口测试错误' }) }));
  await group.evaluate(() => { fixture.$refs.target.form.registrationDeadline = '2026-09-25T09:00'; });
  await save.click(); await visible(group, '接口测试错误'); await close(group);
  await group.close();
  const activities = await setup(5173, '/src/components/my-projects/manage/ActivitiesPanel.vue');
  await activities.evaluate(() => { fixture.$refs.target.startCreate(); });
  await activities.locator('button[type="submit"]').click(); await visible(activities, '请'); await close(activities);
  await activities.locator('button[type="submit"]').click(); await visible(activities, '请'); await close(activities);
  await activities.close();
  assert.deepEqual(errors, []);
  console.log('PASS: all four apps, global visibility, deduplication, focus, confirmations, repeated saves, deadline boundary, API failures.');
} finally { await browser.close(); }
