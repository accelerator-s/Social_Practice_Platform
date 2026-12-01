import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
const base = process.env.INSPECT_BASE || 'http://localhost:5173';
const out = '../docs/reviews/assets/auth-alignment';
await fs.mkdir(out, { recursive: true });
const browser = await chromium.launch();
const results = [];
const selectors = ['.login-scene__eyebrow','.auth-hero__subtitle','.auth-hero__tags','.auth-hero__features'];
async function metrics(page) {
  return page.evaluate(selectors => selectors.map(selector => {
    const el = document.querySelector(selector), rect = el.getBoundingClientRect();
    return { selector, text: el.innerText, x: rect.x, y: rect.y, width: rect.width, height: rect.height };
  }), selectors);
}
try {
  for (const locale of ['zh','en']) for (const theme of ['light','dark']) for (const width of [1764,1440]) {
    const page = await browser.newPage({viewport:{width,height:892}});
    await page.addInitScript(t => localStorage.setItem('theme',t),theme);
    const clip = {x:0,y:590,width:Math.floor(width * 0.25),height:110};
    await page.goto(`${base}/unauth/${locale}/login`);
    await page.locator('.auth-card').waitFor();await page.evaluate(() => document.fonts.ready);
    const expected = await metrics(page);
    const landscape = await page.screenshot({clip});
    await page.goto(`${base}/unauth/${locale}/register`);
    await page.locator('.auth-card').waitFor();await page.evaluate(() => document.fonts.ready);
    assert.deepEqual(await metrics(page),expected,`${locale} ${theme} ${width}: hero layout mismatch`);
    assert.ok(landscape.equals(await page.screenshot({clip})), 'Scenery pixels moved between login and register');
    if(locale === 'zh' && width === 1764) await page.screenshot({path:`${out}/register-${theme}.png`});
    await page.locator('.auth-card__submit').click();
    await page.locator('.auth-field__msg').first().waitFor();
    assert.ok(landscape.equals(await page.screenshot({clip})), 'Scenery moved after validation expanded the form');
    await page.route('**/api/auth/register',r => r.fulfill({status:200,contentType:'application/json',body:'{}'}));
    await page.locator('#reg-email').fill('example@sjtu.edu.cn');
    await page.locator('#reg-password').fill('example-password');
    await page.locator('#reg-confirm').fill('example-password');
    await page.locator('.auth-card__submit').click();await page.locator('#reg-code').waitFor();
    assert.deepEqual(await metrics(page),expected);
    assert.ok(landscape.equals(await page.screenshot({clip})), 'Scenery moved after entering verification');
    results.push({locale,theme,width,matchingHero:true,matchingBackgroundPixels:true,stableDuringValidationAndVerification:true});
    await page.close();
  }
  await fs.writeFile(`${out}/report.json`,JSON.stringify(results,null,2)+'\n');
  console.log(`Passed ${results.length} page alignment and background pixel comparisons.`);
} finally { await browser.close(); }
