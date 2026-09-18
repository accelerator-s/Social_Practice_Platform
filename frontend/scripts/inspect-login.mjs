// Visual checks use real pages; login error/pending checks use a mocked API.
import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
const base = process.env.INSPECT_BASE || 'http://localhost:5173';
const out = path.resolve(process.env.INSPECT_OUT || '../docs/reviews/assets/login-replica');
await fs.mkdir(out, { recursive: true });
const browser = await chromium.launch();
const results = [];
try {
  for (const locale of ['zh', 'en']) for (const theme of ['dark', 'light']) {
    for (const [name, width, height] of [['desktop',1764,892],['laptop',1440,900],['compact',1101,700],['tablet',1024,768],['mobile',390,844],['narrow',320,568]]) {
      const page = await browser.newPage({ viewport: { width, height } });
      const errors = [];
      page.on('pageerror', e => errors.push(e.message));
      page.on('response', r => { if(r.status() >= 400) errors.push(`${r.status()} ${r.url()}`); });
      await page.addInitScript(t => localStorage.setItem('theme', t), theme);
      await page.goto(`${base}/unauth/${locale}/login`);
      await page.locator('#login-account').waitFor();
      await page.evaluate(() => document.fonts.ready);
      await page.locator('.auth-card__submit').scrollIntoViewIfNeeded();
      const layout = await page.evaluate(() => ({
        boxes: [...document.querySelectorAll('.auth-card,.auth-input,.auth-card__submit,.login-scene__header')].map(el => ({ className:el.className, ...el.getBoundingClientRect().toJSON() })),
        overflow: document.documentElement.scrollWidth > innerWidth,
        gradients: [...document.querySelectorAll('.login-scene *')].filter(el => getComputedStyle(el).backgroundImage.includes('gradient')).length,
        cardColor: getComputedStyle(document.querySelector('.auth-card')).backgroundColor,
        serifLoaded: document.fonts.check('900 84px "Login Serif"', '欢迎回来'),
        handLoaded: document.fonts.check('300 25px "Login Hand"', '以实践丈量山河'),
      }));
      assert.equal(layout.overflow,false);
      assert.equal(layout.gradients,0);
      assert.ok(layout.boxes.every(r => r.x >= -1 && r.right <= width + 1), `${locale} ${theme} ${name} overflow`);
      assert.equal(layout.cardColor,theme === 'dark' ? 'rgb(27, 39, 35)' : 'rgb(255, 255, 255)');
      if (width > 1100) assert.ok(layout.serifLoaded);
      if (locale === 'zh') assert.ok(layout.handLoaded);
      assert.deepEqual(errors,[]);
      if(['desktop','mobile'].includes(name)) await page.screenshot({path:path.join(out,`${locale}-${theme}-${name}.png`),fullPage:true});
      results.push({locale,theme,viewport:name,...layout,errors});
      await page.close();
    }
  }
  const page = await browser.newPage({viewport:{width:1764,height:892}});
  await page.addInitScript(() => localStorage.setItem('theme','dark'));
  await page.goto(`${base}/unauth/zh/login?returnTo=%2Fzh%2Fworkspace%2Fprojects`);
  await page.locator('#login-account').fill('example');
  await page.locator('#login-password').fill('example-password');
  await page.locator('.auth-input__eye').click();
  assert.equal(await page.locator('#login-password').getAttribute('type'),'text');
  await page.locator('.auth-input__eye').click();
  assert.equal(await page.locator('#login-password').getAttribute('type'),'password');
  await page.locator('.login-scene__theme').click();
  assert.equal(await page.locator('html').getAttribute('data-theme'),'light');
  await page.locator('.lang-toggle').click();await page.waitForURL('**/en/login?*');
  assert.equal(new URL(page.url()).searchParams.get('returnTo'),'/zh/workspace/projects');
  await page.locator('.lang-toggle').click();await page.waitForURL('**/zh/login?*');
  let requests=0, releaseRequest;
  const gate = new Promise(resolve => { releaseRequest=resolve; });
  await page.route('**/api/auth/login',async route => {
    requests++;
    assert.deepEqual(route.request().postDataJSON(),{account:'example',password:'example-password'});
    await gate;
    await route.fulfill({status:401,contentType:'application/json',body:JSON.stringify({message:'账号或密码错误'})});
  });
  const requested=page.waitForRequest('**/api/auth/login');
  await page.locator('.auth-card__submit').click();await requested;
  assert.ok(await page.locator('.auth-card__submit').isDisabled());
  await page.locator('#login-password').press('Enter');
  releaseRequest();
  await page.locator('[role="alert"]').waitFor();
  assert.equal(await page.locator('[role="alert"]').innerText(),'账号或密码错误');
  assert.ok(await page.locator('.auth-card__submit').isEnabled());assert.equal(requests,1);
  assert.match(page.url(),/\/zh\/login/);
  await page.locator('.auth-card__hint a').click();await page.waitForURL('**/zh/register');
  assert.equal(await page.locator('.login-scene--flow').count(),1);
  await page.goto(`${base}/unauth/zh/login`);
  await page.locator('.auth-field__head a').click();await page.waitForURL('**/zh/reset');
  assert.equal(await page.locator('.login-scene--flow').count(),1);
  await fs.writeFile(path.join(out,'report.json'),JSON.stringify({layoutChecks:results,interactions:{passwordToggle:true,themeToggle:true,languageToggle:true,returnToPreserved:true,mockedLoginError:true,duplicateSubmissionPrevented:true,registerLink:true,resetLink:true},limitation:'The login API was mocked; real authentication was not tested.'},null,2)+'\n');
  console.log(`Passed ${results.length} layout checks and login interaction checks.`);
} finally { await browser.close(); }
