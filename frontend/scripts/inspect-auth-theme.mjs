// Shared auth theme, responsive layouts and mocked verification/reset flows.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
const base = process.env.INSPECT_BASE || 'http://localhost:5173';
const out = process.env.INSPECT_OUT || '../docs/reviews/assets/auth-theme';
await fs.mkdir(out, { recursive: true });
const browser = await chromium.launch();
const report = [];
try {
  for (const locale of ['zh', 'en']) for (const theme of ['light', 'dark']) {
    for (const [device, width, height] of [['desktop',1764,892],['mobile',390,844],['narrow',320,568]]) {
      for (const state of ['login','register','verify','reset-request','reset-password']) {
        const page = await browser.newPage({ viewport: { width, height } });
        const errors = [], landscapes = [];
        page.on('pageerror', e => errors.push(e.message));
        page.on('request', r => { if (/login-landscape/.test(r.url())) landscapes.push(r.url()); });
        page.on('response', r => { if (r.status() >= 400) errors.push(`${r.status()} ${r.url()}`); });
        await page.addInitScript(t => localStorage.setItem('theme', t), theme);
        let registrationPayload;
        await page.route('**/api/auth/register', async route => {
          registrationPayload = route.request().postDataJSON();
          await route.fulfill({status:200,contentType:'application/json',body:'{}'});
        });
        const route = state.startsWith('reset') ? 'reset' : state === 'verify' ? 'register' : state;
        const hash = state === 'reset-password' ? '#code=mock-flow&email=example%40sjtu.edu.cn' : '';
        await page.goto(`${base}/unauth/${locale}/${route}${hash}`);
        await page.locator('.auth-card').waitFor();
        if (state === 'verify') {
          await page.locator('#reg-email').fill('example@sjtu.edu.cn');
          await page.locator('#reg-password').fill('example-password');
          await page.locator('#reg-confirm').fill('example-password');
          await page.locator('.auth-card__submit').click();
          await page.locator('#reg-code').waitFor();
          assert.equal(registrationPayload.email,'example@sjtu.edu.cn');
        }
        await page.evaluate(() => document.fonts.ready);
        const result = await page.evaluate(() => {
          const card = document.querySelector('.auth-card');
          const scene = document.querySelector('.login-scene');
          const visible = el => el.getClientRects().length > 0;
          const boxes = [...document.querySelectorAll('.auth-card, .auth-input, .auth-card__submit, .auth-card__footer')].filter(visible).map(el => el.getBoundingClientRect().toJSON());
          return {
            cardColor: getComputedStyle(card).backgroundColor,
            background: getComputedStyle(scene).backgroundImage,
            copyright: getComputedStyle(document.querySelector('.login-scene__copyright')).color,
            signature: getComputedStyle(document.querySelector('.login-scene__signature')).color,
            overflow: boxes.some(r => r.left < 0 || r.right > innerWidth + 1),
            footerAfterCard: innerWidth <= 1100 || document.querySelector('.login-scene__copyright').getBoundingClientRect().top > card.getBoundingClientRect().bottom,
            gradients: [...document.querySelectorAll('.login-scene *')].some(el => getComputedStyle(el).backgroundImage.includes('gradient')),
          };
        });
        assert.equal(result.overflow,false,JSON.stringify({locale,theme,device,state,result}));
        assert.equal(result.footerAfterCard,true);
        assert.equal(result.gradients,false);
        assert.equal(result.cardColor,theme === 'dark' ? 'rgb(27, 39, 35)' : 'rgb(255, 255, 255)');
        if (width <= 768) { assert.equal(result.background,'none'); assert.deepEqual(landscapes,[]); }
        if (theme === 'light') { assert.equal(result.copyright,'rgb(36, 62, 53)'); assert.equal(result.signature,'rgb(36, 62, 53)'); }
        assert.deepEqual(errors,[]);
        if (locale === 'zh' && device !== 'narrow') {
          await page.screenshot({path:`${out}/${state}-${theme}-${device}.png`,fullPage:true});
        }
        report.push({locale,theme,device,state,...result,errors});
        await page.close();
      }
    }
  }
  // Exercise reset progression without sending mail or changing a real password.
  const page = await browser.newPage({viewport:{width:390,height:844}});
  await page.route('**/api/auth/password/reset-request', r => r.fulfill({status:200,contentType:'application/json',body:'{"flowCode":"mock-flow"}'}));
  let resetPayload;
  await page.route('**/api/auth/password/reset', async r => {
    resetPayload = r.request().postDataJSON();
    await r.fulfill({status:200,contentType:'application/json',body:'{}'});
  });
  await page.goto(`${base}/unauth/zh/reset`);
  await page.locator('.auth-card__submit').click();
  await page.locator('.auth-field__msg').waitFor();
  await page.locator('#reset-email').fill('example@sjtu.edu.cn');
  await page.locator('.auth-card__submit').click();
  await page.locator('#reset-code').waitFor();
  await page.locator('#reset-code').fill('123456');
  await page.locator('#reset-password').fill('example-password');
  await page.locator('#reset-confirm').fill('example-password');
  await page.locator('.auth-card__submit').click();
  await page.waitForURL('**/zh/login');
  assert.equal(resetPayload.flowCode,'mock-flow');
  assert.equal(resetPayload.code,'123456');
  await page.route('**/api/auth/register', r => r.fulfill({status:200,contentType:'application/json',body:'{}'}));
  await page.route('**/api/auth/email/verify', r => r.fulfill({status:200,contentType:'application/json',body:'{}'}));
  await page.goto(`${base}/unauth/zh/register`);
  await page.locator('#reg-email').fill('example@sjtu.edu.cn');
  await page.locator('#reg-password').fill('example-password');
  await page.locator('#reg-confirm').fill('example-password');
  await page.locator('.auth-card__submit').click();
  await page.locator('#reg-code').fill('123456');
  await page.locator('.auth-card__submit').click();
  await page.waitForURL('**/zh/login');
  await fs.writeFile(`${out}/report.json`,JSON.stringify({checks:report,mockedRegistrationAndReset:true,realEmailAndAuthenticationTested:false},null,2)+'\n');
  console.log(`Passed ${report.length} auth theme checks and mocked registration/reset flows.`);
} finally { await browser.close(); }
