// Run with the portal Vite server on 5173. All API requests are intercepted.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import { fileURLToPath } from 'node:url';
import { mkdir } from 'node:fs/promises';
const browser = await chromium.launch({ headless: true });
const errors = [];
const output = fileURLToPath(new URL('../../.inspection/outcomes/', import.meta.url));
const page = await browser.newPage({ viewport: { width: 1280, height: 960 } });
page.on('pageerror', error => errors.push(error.message));
let viewer = 7;
const categories = [{ id: '1', name: '调研报告', description: '记录调查过程与研究发现。' }];
await page.route('**/api/**', async route => {
  const request = route.request();
  const path = new URL(request.url()).pathname;
  if (path === '/api/workspace/projects/1/outcomes/stats') return route.fulfill({ json: {
    total: 3, approved: 1, pending: 1, rejected: 1, fileBytes: 0,
    types: { image: 0, video: 0, article: 0, text: 2, link: 1 },
    authors: [{ id: '7', name: '张同学', count: 3 }],
    trend: Object.fromEntries(Array.from({ length: 30 }, (_, i) => ['2026-01-' + String(i + 1).padStart(2, '0'), i % 2])),
  } });
  if (path === '/api/account/me') return route.fulfill({ json: { id: viewer, role: 'student' } });
  if (path.endsWith('/versions/1/restore')) {
    assert.equal(new URL(request.url()).searchParams.get('expected'), '2');
    return route.fulfill({ json: { id: '11', revision: 3, title: '旧稿', status: 'pending', type: 'text', content: '第一版正文' } });
  }
  if (path === '/api/outcomes/11/versions') return route.fulfill({ json: [
    { revision: 2, type: 'link', title: '媒体报道', submittedAt: '2026-01-02T00:00:00Z', status: 'rejected' },
    { revision: 1, type: 'text', title: '旧稿', submittedAt: '2026-01-01T00:00:00Z', status: 'rejected',
      reviewedAt: '2026-01-01T01:00:00Z', reviewNote: '请补充出处' },
  ] });
  if (path.startsWith('/api/outcomes/11/versions/')) return route.fulfill({ json: {
    id: path, type: 'text', title: '报告', content: path.endsWith('/1') ? '第一版正文' : '新版正文',
  } });
  const data = request.method() === 'GET' ? categories : { id: '2', ...request.postDataJSON() };
  await route.fulfill({ contentType: 'application/json', body: JSON.stringify(data) });
});
await page.route('**/__outcomes_check', route => route.fulfill({ contentType: 'text/html', body: '<html lang="zh"><body><main style="max-width:960px;margin:40px auto;padding:20px"><div id="fixture"></div></main></body></html>' }));
try {
  await page.goto('http://localhost:5173/__outcomes_check');
  await page.evaluate(async () => {
    const entry = await (await fetch('/src/main.js')).text();
    const load = async name => (await import(entry.match(new RegExp(`import ${name} from "([^"]+)"`))[1])).default;
    const Vue = await load('Vue'), i18n = await load('i18n');
    Vue.use(await load('feedbackPlugin'), { i18n });
    const shared = entry.match(/import i18n from "([^"]+)"/)[1].split('/i18n/')[0];
    await import(`${shared}/styles/main.css`);
    document.documentElement.style.cssText = 'height:auto;overflow:auto';
    document.body.style.cssText = 'height:auto;overflow:auto';
    const { default: Panel } = await import('/src/components/my-projects/manage/OutcomesPanel.vue');
    window.fixture = new Vue({ i18n, data: () => ({ items: [
      { id: '10', title: '乡村调研报告', type: 'text', content: '## 调研发现\n\n**访谈记录**\n\n<script>window.xss = true</script>\n\n[恶意链接](javascript:alert(1))', status: 'pending', category: { id: '1', name: '调研报告', description: '记录调查过程与研究发现。' } },
      { id: '13', title: '结项报告', type: 'text', status: 'approved', reviewNote: '内容完整', submittedAt: '2026-01-01T10:00:00Z', submitterId: '7' },
      { id: '11', revision: 2, title: '媒体报道', type: 'link', url: 'https://news.example.com/report', status: 'rejected', canResubmit: true, reviewNote: '请补充报道说明。' },
    ] }), render(h) { return h(Panel, { ref: 'panel', props: { active: true, projectId: '1', members: [{ id: 7, name: '张同学' }], outcomes: this.items, canManage: true, canManageCategories: true }, on: {
      updated: row => { this.items = this.items.map(item => item.id === row.id ? row : item); },
      submit: (payload, done) => { window.submitted = payload; done(); },
      resubmit: (id, payload, done) => { window.resubmitted = { id, payload }; done(); },
    } }); } }).$mount('#fixture');
  });
  await page.getByRole('heading', { name: '成果', exact: true }).waitFor();
  const board = page.locator('.stats');
  await board.getByText('50%', { exact: true }).waitFor();
  await board.locator('.base-select__trigger').click();
  await page.getByRole('option', { name: '近 7 天' }).click();
  assert.equal(await board.locator('.bars button').count(), 7);
  const rejected = board.locator('.figures button').last();
  await rejected.click();
  assert.equal(await page.locator('.outcomes__item').count(), 1);
  assert.match(await page.locator('.outcomes__item').innerText(), /媒体报道/);
  await rejected.click();
  assert.equal(await page.locator('.outcomes__item').count(), 3);
  const search = page.getByRole('searchbox');
  await search.fill('张同学');
  assert.equal(await page.locator('.outcomes__item').count(), 1);
  assert.equal(await page.locator('.outcomes__approved').innerText(), '通过意见：内容完整');
  assert.equal(await page.locator('.outcomes__error').count(), 0);
  await page.locator('.outcomes__filters .base-select__trigger').click();
  await page.getByRole('option', { name: '已驳回' }).click();
  assert.equal(await page.locator('.outcomes__item').count(), 0);
  await page.getByRole('button', { name: '重置', exact: true }).click();
  await page.getByRole('button', { name: '预览', exact: true }).first().click();
  assert.equal(await page.locator('.markdown-view script').count(), 0);
  assert.equal(await page.locator('.markdown-view a[href^="javascript:"]').count(), 0);
  assert.equal(await page.evaluate(() => window.xss), undefined);
  assert.equal(await page.locator('.markdown-view strong').innerText(), '访谈记录');
  await page.getByRole('button', { name: '新建分类', exact: true }).click();
  await page.locator('#out-category-name').fill('影像纪实');
  await page.locator('#out-category-description').fill('图片和短片记录。');
  await page.getByRole('button', { name: '保存', exact: true }).click();
  await page.locator('.cat-manager__list').getByText('影像纪实', { exact: true }).waitFor();
  await page.getByRole('button', { name: '添加成果', exact: true }).click();
  await page.locator('#out-title:enabled').waitFor();
  await page.locator('#out-files').setInputFiles([
    { name: '照片一.png', mimeType: 'image/png', buffer: Buffer.from('test') },
    { name: '照片二.png', mimeType: 'image/png', buffer: Buffer.from('test') },
  ]);
  assert.equal(await page.locator('.file-drop__item').count(), 2);
  await page.locator('.file-drop__remove').first().click();
  assert.equal(await page.locator('#out-title').inputValue(), '照片二');
  await page.locator('#out-title').fill('自定义标题');
  const addPhoto = () => page.locator('#out-files').setInputFiles({ name: '三.png', mimeType: 'image/png', buffer: Buffer.from('test') });
  await addPhoto();
  await page.locator('.file-drop__remove').last().click();
  assert.equal(await page.locator('#out-title').inputValue(), '自定义标题');
  await addPhoto();
  assert((await page.locator('.card-preview__note').innerText()).includes('2'));
  await page.getByText(/草稿已保存到本机/).waitFor();
  await page.evaluate(() => fixture.$refs.panel.closeForm());
  await page.getByRole('button', { name: '添加成果', exact: true }).click();
  await page.getByRole('button', { name: '恢复草稿' }).waitFor();
  await page.evaluate(() => fixture.$refs.panel.closeForm());
  viewer = 8;
  await page.getByRole('button', { name: '添加成果', exact: true }).click();
  await page.locator('#out-title:enabled').waitFor();
  assert.equal(await page.locator('.file-drop__item').count(), 0);
  await page.evaluate(() => fixture.$refs.panel.closeForm());
  viewer = 7;
  await page.getByRole('button', { name: '添加成果', exact: true }).click();
  await page.getByRole('button', { name: '恢复草稿' }).click();
  assert.equal(await page.locator('.file-drop__item').count(), 2);
  assert.equal(await page.evaluate(async () => fixture.$refs.panel.$refs.editor.form.resourceFiles[0].text()), 'test');
  await page.getByRole('button', { name: '提交 2 项', exact: true }).click();
  assert.equal(await page.evaluate(() => window.submitted.resourceFiles.length), 2);
  await page.getByRole('button', { name: '添加成果', exact: true }).click();
  await page.getByRole('radio', { name: /文字成果/ }).click();
  await page.locator('#out-title').fill('实践手记');
  await page.locator('.md-editor__input').fill('## 实践手记\n\n记录**实地发现**。');
  await page.locator('.outcomes__item-actions').getByText('重新提交').click();
  await page.locator('.feedback-dialog__messages').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('.feedback-dialog__messages').waitFor({ state: 'hidden' });
  assert.equal(await page.locator('#out-title').inputValue(), '实践手记');
  assert.equal(await page.locator('.md-editor__input').inputValue(), '## 实践手记\n\n记录**实地发现**。');
  await mkdir(output, { recursive: true });
  await page.evaluate(() => window.scrollTo(0, 0));
  await page.screenshot({ path: output + 'desktop.png', fullPage: true });
  await page.setViewportSize({ width: 390, height: 844 });
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
  await page.screenshot({ path: output + 'mobile.png', fullPage: true });
  await page.evaluate(() => document.documentElement.setAttribute('data-theme', 'dark'));
  await page.screenshot({ path: output + 'dark.png', fullPage: true });
  await page.getByRole('button', { name: '提交审核', exact: true }).click();
  assert.equal(await page.evaluate(() => window.submitted.type), 'text');
  await page.locator('.out-form').waitFor({ state: 'detached' });
  await page.getByRole('button', { name: '重新提交', exact: true }).click();
  assert.equal(await page.locator('#out-url').inputValue(), 'https://news.example.com/report');
  await page.locator('#out-url').fill('javascript:alert(1)');
  await page.getByRole('button', { name: '重新提交', exact: true }).first().click();
  await page.getByRole('alert').getByText('请填写完整的 HTTP 或 HTTPS 链接').waitFor();
  await page.locator('#out-url').fill('https://news.example.com/fixed');
  await page.getByRole('button', { name: '重新提交', exact: true }).first().click();
  assert.equal(await page.evaluate(() => window.resubmitted.payload.url), 'https://news.example.com/fixed');
  await page.getByRole('button', { name: '预览', exact: true }).last().click();
  await page.getByRole('button', { name: '版本与审核记录' }).click();
  await page.getByText(/请补充出处/).waitFor();
  await page.getByRole('button', { name: '与最新版对比' }).click();
  await page.getByText('第一版正文').waitFor();
  await page.getByText('新版正文').waitFor();
  await page.getByRole('button', { name: '收起版本记录' }).click();
  const linkMedia = page.locator('.outcome-media').filter({ has: page.locator('.outcome-media__link') });
  assert.equal(await linkMedia.getByRole('link', { name: /打开原网页/ }).getAttribute('href'), 'https://news.example.com/report');
  assert.equal(await linkMedia.locator('p, button, iframe').count(), 0);
  await page.getByRole('button', { name: '版本与审核记录' }).click();
  await page.getByRole('button', { name: '恢复并送审' }).click();
  await page.getByRole('button', { name: '确认', exact: true }).click();
  await page.getByText('已恢复为 V3，等待管理员审核。').waitFor();
  assert.equal(await page.evaluate(() => fixture.items.find(x => x.id === '11').status), 'pending');
  // A local two-page PDF exercises the real worker, canvas rendering, pagination and zoom.
  const objects = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Resources << >> /Contents 5 0 R >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Resources << >> /Contents 5 0 R >>',
    '<< /Length 26 >>\nstream\n0 0 1 rg 20 20 50 50 re f\nendstream',
  ];
  let pdf = '%PDF-1.4\n';
  const offsets = [0];
  objects.forEach((obj, i) => { offsets.push(Buffer.byteLength(pdf)); pdf += `${i + 1} 0 obj\n${obj}\nendobj\n`; });
  const xref = Buffer.byteLength(pdf);
  pdf += `xref\n0 6\n0000000000 65535 f \n${offsets.slice(1).map(n => `${String(n).padStart(10, '0')} 00000 n \n`).join('')}trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`;
  await page.route('**/api/outcomes/12/resource', route => route.fulfill({ contentType: 'application/pdf', body: Buffer.from(pdf) }));
  await page.evaluate(() => { fixture.items = [{ id: '12', title: 'PDF 阅读测试', type: 'article', mediaType: 'application/pdf', url: '/api/outcomes/12/resource', status: 'pending' }]; });
  await page.getByRole('button', { name: '预览', exact: true }).click();
  await page.waitForFunction(() => document.querySelector('.outcome-pdf canvas')?.width > 100 && !document.querySelector('.outcome-pdf [role="status"]'));
  assert.equal(await page.locator('.outcome-pdf [role="alert"]').count(), 0);
  assert((await page.locator('.outcome-pdf__toolbar').innerText()).includes('1 / 2'));
  await page.getByRole('button', { name: '下一页', exact: true }).click();
  await page.getByRole('button', { name: '上一页', exact: true }).waitFor();
  assert((await page.locator('.outcome-pdf__toolbar').innerText()).includes('2 / 2'));
  await page.getByRole('button', { name: '放大', exact: true }).click();
  assert((await page.locator('.outcome-pdf__toolbar').innerText()).includes('125%'));
  await page.screenshot({ path: output + 'pdf.png', fullPage: true });
  assert.deepEqual(errors, []);
  console.log('Outcome UI checks passed: draft attachments, version comparison, restore, category creation, batch selection, rich text, XSS, resubmission, direct website link, responsive layouts, PDF worker, pagination and zoom.');
} finally { await browser.close(); }
