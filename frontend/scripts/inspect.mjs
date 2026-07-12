// 一次性页面巡检脚本（仅本地，临时）：用 Playwright + Chromium 遍历核心路由，
// 亮/暗双主题各截一张全页图，并程序化检查：横向溢出、主题变量、空元素、对比度。
// 用法：node scripts/inspect.mjs   产物写入 /tmp 下 inspect-shots/ 与 stdout 的 JSON 汇总。
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";

const OUT = "/tmp/inspect-shots";
fs.rmSync(OUT, { recursive: true, force: true });
fs.mkdirSync(OUT, { recursive: true });

// 每条：app 名 + 该路由的访问 URL + 简短说明。
const ROUTES = [
  ["portal", "http://localhost:5173/zh", "首页(3D地图)"],
  ["portal", "http://localhost:5173/zh/projects", "项目库"],
  ["portal", "http://localhost:5173/zh/projects/yan-an", "项目详情"],
  ["portal", "http://localhost:5173/zh/projects/yan-an/results", "成果库"],
  ["portal", "http://localhost:5173/zh/projects/yan-an/apply", "活动报名"],
  ["unauth", "http://localhost:5174/unauth/zh/login", "登录"],
  ["unauth", "http://localhost:5174/unauth/zh/register", "注册"],
  ["unauth", "http://localhost:5174/unauth/zh/reset", "找回密码"],
  ["portal", "http://localhost:5173/zh/account", "用户中心"],
  ["portal", "http://localhost:5173/zh/account/password", "修改密码"],
  ["portal", "http://localhost:5173/zh/account/edit", "个人信息编辑"],
  ["portal", "http://localhost:5173/zh/account/avatar", "修改头像"],
  ["portal", "http://localhost:5173/zh/notifications", "通知中心"],
  ["portal", "http://localhost:5173/zh/workspace/projects", "我的项目"],
  ["portal", "http://localhost:5173/zh/workspace/projects/wp-3001", "项目管理(负责人)"],
  ["portal", "http://localhost:5173/zh/workspace/projects/wp-3002", "项目管理(队员)"],
  ["portal", "http://localhost:5173/zh/workspace/projects/wp-3001/edit", "四步项目编辑"],
  ["portal", "http://localhost:5173/zh/results", "公开成果库"],
  ["portal", "http://localhost:5173/zh/results/yan-an-r1", "公开成果详情"],
  ["portal", "http://localhost:5173/zh/404", "404"],
  ["admin", "http://localhost:5175/admin/zh", "审核首页"],
  ["admin", "http://localhost:5175/admin/zh/reviews/projects", "项目审核列表"],
  ["admin", "http://localhost:5175/admin/zh/reviews/projects/pr-7001", "项目审核详情"],
  ["admin", "http://localhost:5175/admin/zh/reviews/outcomes", "成果审核列表"],
  ["admin", "http://localhost:5175/admin/zh/reviews/outcomes/or-8001", "成果审核详情"],
  ["admin", "http://localhost:5175/admin/zh/records", "审核记录"],
  ["admin", "http://localhost:5175/admin/zh/manage/projects", "项目管理"],
  ["admin", "http://localhost:5175/admin/zh/map-config", "首页地图配置"],
  ["superadmin", "http://localhost:5176/superadmin/zh", "运维总览"],
  ["superadmin", "http://localhost:5176/superadmin/zh/users", "用户管理列表"],
  ["superadmin", "http://localhost:5176/superadmin/zh/users/u-1024", "用户详情"],
  ["superadmin", "http://localhost:5176/superadmin/zh/governance", "行为异常检测"],
  ["superadmin", "http://localhost:5176/superadmin/zh/monitoring", "流量监控"],
  ["superadmin", "http://localhost:5176/superadmin/zh/alerts", "告警中心"],
  ["superadmin", "http://localhost:5176/superadmin/zh/audit", "操作日志"],
  ["superadmin", "http://localhost:5176/superadmin/zh/stats", "运行统计"],
  ["showcase", "http://localhost:5177/", "组件画廊"],
  ["showcase", "http://localhost:5177/scenarios", "场景预演"],
  // 英文抽检：确认 en 字典渲染、无缺键回退。
  ["portal", "http://localhost:5173/en", "首页(EN)"],
  ["portal", "http://localhost:5173/en/projects", "项目库(EN)"],
  ["portal", "http://localhost:5173/en/projects/yan-an", "项目详情(EN)"],
  ["portal", "http://localhost:5173/en/account", "用户中心(EN)"],
  ["unauth", "http://localhost:5174/unauth/en/login", "登录(EN)"],
  ["admin", "http://localhost:5175/admin/en", "审核首页(EN)"],
];

const THEMES = ["light", "dark"];
const VIEWPORT = { width: 1366, height: 900 };

// 可选：只巡检指定应用（逗号分隔），便于聚焦某控制台快速回归，例如
// INSPECT_APPS=admin,superadmin node scripts/inspect.mjs；缺省则全量。
const ONLY_APPS = process.env.INSPECT_APPS
  ? new Set(process.env.INSPECT_APPS.split(",").map((s) => s.trim()))
  : null;

// 页面内诊断：返回排版/主题/元素完整性相关的可量化信号。
function diagnose() {
  const docEl = document.documentElement;
  const cs = getComputedStyle(docEl);
  const themeVars = {};
  for (const v of ["--paper", "--surface", "--ink", "--pencil", "--border", "--danger", "--ok", "--on-accent"]) {
    themeVars[v] = cs.getPropertyValue(v).trim();
  }
  const dataTheme = docEl.getAttribute("data-theme") || docEl.className || "(none)";

  // 1) 横向溢出：内容宽度超过视口宽度。
  const horizontalOverflow = Math.max(0, document.body.scrollWidth - window.innerWidth);

  // 2) 溢出元素：右边界超出视口的可见元素（排查贴边/超宽卡片）。
  const overflowers = [];
  const vw = window.innerWidth;
  document.querySelectorAll("body *").forEach((el) => {
    const r = el.getBoundingClientRect();
    if (r.width === 0 || r.height === 0) return;
    if (r.right > vw + 2) {
      overflowers.push({
        tag: el.tagName.toLowerCase(),
        cls: (el.className || "").toString().slice(0, 40),
        right: Math.round(r.right),
        w: Math.round(r.width),
      });
    }
  });

  // 3) 空容器：有边框/背景但无任何可见内容的块（疑似缺图/缺数据）。
  const emptyBoxes = [];
  document.querySelectorAll("section, .card, [class*='card'], main, article").forEach((el) => {
    const r = el.getBoundingClientRect();
    if (r.width < 40 || r.height < 24) return;
    if (el.innerText.trim() === "" && el.querySelectorAll("img,svg,canvas,video,input,button").length === 0) {
      emptyBoxes.push({ tag: el.tagName.toLowerCase(), cls: (el.className || "").toString().slice(0, 40), w: Math.round(r.width), h: Math.round(r.height) });
    }
  });

  // 4) 破图：自然尺寸为 0 的 <img>（加载失败/路径错）。
  const brokenImgs = [];
  document.querySelectorAll("img").forEach((img) => {
    if (img.complete && img.naturalWidth === 0) brokenImgs.push(img.getAttribute("src") || "(no src)");
  });

  // 5) 低对比：抽样正文文本，计算与其背景的亮度差，过低则标记。
  // 用一个 1x1 canvas 把任意 CSS 颜色字符串（含 color-mix()/color(srgb ...)/rgba）解析为真实 RGBA，
  // 避免手写正则误解析 0~1 范围的 srgb 分量。
  const _cv = document.createElement("canvas");
  _cv.width = _cv.height = 1;
  const _cx = _cv.getContext("2d", { willReadFrequently: true });
  function toRGBA(color) {
    _cx.clearRect(0, 0, 1, 1);
    _cx.fillStyle = "#000";
    _cx.fillStyle = color; // 非法值会被忽略，保持 #000
    _cx.fillRect(0, 0, 1, 1);
    const d = _cx.getImageData(0, 0, 1, 1).data;
    return [d[0], d[1], d[2], d[3] / 255];
  }
  // 把半透明前景/背景按 alpha 合成到一个不透明底色上，得到最终可见色。
  function over(top, bottom) {
    const a = top[3];
    return [
      top[0] * a + bottom[0] * (1 - a),
      top[1] * a + bottom[1] * (1 - a),
      top[2] * a + bottom[2] * (1 - a),
      1,
    ];
  }
  function lum(rgb) {
    const [r, g, b] = [rgb[0], rgb[1], rgb[2]].map((c) => {
      c /= 255;
      return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * r + 0.7152 * g + 0.0722 * b;
  }
  // 逐层向上合成背景：从元素自身往父级累加每层 background-color，直到 alpha 达到不透明。
  function effectiveBg(el) {
    const pageBg = toRGBA(getComputedStyle(document.body).backgroundColor);
    const base = pageBg[3] >= 1 ? pageBg : [255, 255, 255, 1];
    const layers = [];
    let cur = el;
    while (cur) {
      const c = toRGBA(getComputedStyle(cur).backgroundColor);
      if (c[3] > 0) layers.push(c);
      cur = cur.parentElement;
    }
    // 从最底层（页面）向上合成
    let acc = base;
    for (let i = layers.length - 1; i >= 0; i--) acc = over(layers[i], acc);
    return acc;
  }
  // 只检查叶子文本节点（避免父容器重复计 innerText），用户标准：所有文字都要看得清、不与背景融为一体。
  // 阈值 3.0：低于此值视为偏融背景；<1.6 视为严重（近乎不可读）。
  const lowContrast = [];
  const textEls = [...document.querySelectorAll("p, h1, h2, h3, h4, h5, a, span, li, label, button, time, dt, dd, strong, small")];
  for (const el of textEls) {
    const ownText = [...el.childNodes].filter((n) => n.nodeType === 3).map((n) => n.textContent).join("").trim();
    if (ownText.length < 2) continue; // 只看自己直接持有文本的元素
    const r = el.getBoundingClientRect();
    if (r.width === 0 || r.height === 0) continue;
    const st = getComputedStyle(el);
    if (st.visibility === "hidden" || st.opacity === "0") continue;
    const bgRGBA = effectiveBg(el);
    // 累计自身到祖先的 opacity（CSS opacity 会整体降低元素不透明度，使文字与背景趋同）。
    let cumOpacity = 1;
    for (let p = el; p; p = p.parentElement) {
      const o = parseFloat(getComputedStyle(p).opacity);
      if (!Number.isNaN(o)) cumOpacity *= o;
    }
    // 前景也可能半透明（color 自带 alpha）+ 元素 opacity，二者叠加后合成到背景上。
    const fgRaw = toRGBA(st.color);
    const fgEff = [fgRaw[0], fgRaw[1], fgRaw[2], fgRaw[3] * cumOpacity];
    const fgRGBA = over(fgEff, bgRGBA);
    const lf = lum(fgRGBA), lb = lum(bgRGBA);
    const ratio = (Math.max(lf, lb) + 0.05) / (Math.min(lf, lb) + 0.05);
    const fg = st.color;
    const bg = "rgb(" + bgRGBA.slice(0, 3).map(Math.round).join(",") + ")";
    if (ratio < 3.0) {
      lowContrast.push({
        text: ownText.slice(0, 24),
        cls: (el.className || "").toString().slice(0, 30),
        fg, bg,
        ratio: Math.round(ratio * 100) / 100,
        severe: ratio < 1.6,
      });
    }
  }
  lowContrast.sort((a, b) => a.ratio - b.ratio);

  // 6) 大面积空白 / 布局合理性：
  //    a) 首屏(第一视口高度内)内容填充率 —— 可见元素覆盖的纵向条带占比。
  //    b) 相邻主块之间的最大纵向空隙(gap)，过大说明留白突兀。
  //    c) 内容宽度相对容器是否过窄(宽屏下大量左右留白)。
  const vh = window.innerHeight;
  const main = document.querySelector("main") || document.body;
  const blocks = [...main.children].map((el) => el.getBoundingClientRect()).filter((r) => r.height > 4 && r.width > 4);
  // 首屏覆盖：把首屏按 20px 行切片，统计有内容覆盖的行数。
  let coveredRows = 0;
  const rows = Math.floor(vh / 20);
  for (let i = 0; i < rows; i++) {
    const y = i * 20 + 5;
    const covered = [...main.querySelectorAll("*")].some((el) => {
      const rr = el.getBoundingClientRect();
      if (rr.width < 8 || rr.height < 8) return false;
      const cs2 = getComputedStyle(el);
      const hasInk = el.innerText && el.innerText.trim() || el.tagName === "IMG" || el.tagName === "SVG" || (cs2.backgroundColor !== "rgba(0, 0, 0, 0)" && cs2.backgroundColor !== "transparent") || cs2.borderTopWidth !== "0px";
      return hasInk && rr.top <= y && rr.bottom >= y && rr.left < vw && rr.right > 0;
    });
    if (covered) coveredRows++;
  }
  const firstViewportFill = rows ? Math.round((coveredRows / rows) * 100) : 0;
  // 主块之间最大纵向空隙。
  let maxGap = 0, maxGapAt = 0;
  const sorted = blocks.slice().sort((a, b) => a.top - b.top);
  for (let i = 1; i < sorted.length; i++) {
    const gap = sorted[i].top - sorted[i - 1].bottom;
    if (gap > maxGap) { maxGap = Math.round(gap); maxGapAt = Math.round(sorted[i - 1].bottom); }
  }
  // 内容横向占用：main 实际内容宽度 / 视口宽度。
  const mainRect = main.getBoundingClientRect();
  const contentWidthRatio = Math.round((mainRect.width / vw) * 100);

  return {
    dataTheme,
    themeVars,
    horizontalOverflow,
    overflowers: overflowers.slice(0, 8),
    overflowCount: overflowers.length,
    emptyBoxes: emptyBoxes.slice(0, 8),
    emptyCount: emptyBoxes.length,
    brokenImgs,
    lowContrast: lowContrast.slice(0, 12),
    lowContrastCount: lowContrast.length,
    severeContrastCount: lowContrast.filter((x) => x.severe).length,
    firstViewportFill,
    maxGap,
    maxGapAt,
    contentWidthRatio,
  };
}

// 两种视口：桌面 + 手机。
const DEVICES = [
  { name: "desktop", viewport: { width: 1366, height: 900 }, mobile: false },
  { name: "mobile", viewport: { width: 390, height: 844 }, mobile: true, dpr: 3 },
];

const report = [];

const browser = await chromium.launch();
for (const device of DEVICES) {
  for (const theme of THEMES) {
    const ctx = await browser.newContext({
      viewport: device.viewport,
      deviceScaleFactor: device.dpr || 1,
      isMobile: device.mobile,
      hasTouch: device.mobile,
      colorScheme: theme === "dark" ? "dark" : "light",
    });
    // 预置 localStorage.theme，让应用初始就按目标主题渲染（避免闪烁/默认跟随系统）。
    await ctx.addInitScript((t) => {
      try {
        localStorage.setItem("theme", t);
      } catch (e) {}
    }, theme);
    // 登录态与角色改用 cookie（按主机名共享、跨端口），种 mock token + superadmin 角色，
    // 使受 requiresAuth / roles 守卫的 admin、superadmin 页面直接渲染而非被拦截。
    await ctx.addCookies([
      { name: "social-practice-auth-token", value: "mock-token", domain: "localhost", path: "/" },
      { name: "social-practice-role", value: "superadmin", domain: "localhost", path: "/" },
    ]);

    const page = await ctx.newPage();
    const pageErrors = [];
    page.on("pageerror", (e) => pageErrors.push(String(e).slice(0, 200)));
    page.on("console", (m) => { if (m.type() === "error") pageErrors.push("console:" + m.text().slice(0, 160)); });

    for (const [app, url, label] of ROUTES) {
      if (ONLY_APPS && !ONLY_APPS.has(app)) continue;
      const entry = { app, label, url, theme, device: device.name, ok: true, errors: [] };
      try {
        // 仅 portal 需等网络空闲（3D 地图异步加载 GeoJSON/纹理）；其余应用在 dev 下有 HMR
        // 常驻 WebSocket，networkidle 永不触发会白等到超时，改用 domcontentloaded + 固定 settle。
        const waitMode = app === "portal" ? "networkidle" : "domcontentloaded";
        await page.goto(url, { waitUntil: waitMode, timeout: 20000 });
        await page.waitForTimeout(900); // 等异步 mock 数据(delay 200-500ms)与过渡完成。
        const diag = await page.evaluate(diagnose);
        Object.assign(entry, diag);
        // 控制台壳把主内容放进内部滚动容器（overflow 隐藏），整页截图默认只到首屏；
        // 截图前临时放开高度/overflow，让文档回到自然流，fullPage 才能拍全下方内容。诊断已在此前完成。
        if (app === "admin" || app === "superadmin") {
          await page.evaluate(() => {
            const flat = (sel, extra) => {
              const el = document.querySelector(sel);
              if (el) Object.assign(el.style, { height: "auto", overflow: "visible" }, extra);
            };
            flat(".console");
            flat(".console__body");
            flat(".console__main");
          });
          await page.waitForTimeout(150);
        }
        const safe = `${app}__${label}__${device.name}__${theme}`.replace(/[^\w\u4e00-\u9fa5]+/g, "_");
        const shot = path.join(OUT, safe + ".png");
        await page.screenshot({ path: shot, fullPage: true });
        entry.shot = shot;
        entry.errors = pageErrors.splice(0).filter((x) => !/404|Outdated Optimize Dep|Failed to load resource/.test(x));
      } catch (e) {
        entry.ok = false;
        entry.errors = [String(e).slice(0, 200), ...pageErrors.splice(0)];
      }
      report.push(entry);
    }
    await ctx.close();
  }
}
await browser.close();

fs.writeFileSync(path.join(OUT, "report.json"), JSON.stringify(report, null, 2));

// 控制台精简汇总：只打印有问题的项。404/dep 噪声已在上面过滤。
console.log("\n===== 巡检汇总（仅列出异常项；404/依赖预构建噪声已过滤） =====");
for (const e of report) {
  const flags = [];
  if (!e.ok) flags.push("加载失败");
  if (e.horizontalOverflow > 2) flags.push(`横向溢出${e.horizontalOverflow}px`);
  if (e.overflowCount) flags.push(`超宽元素x${e.overflowCount}`);
  if (e.emptyCount) flags.push(`空容器x${e.emptyCount}`);
  if (e.brokenImgs && e.brokenImgs.length) flags.push(`破图x${e.brokenImgs.length}`);
  if (e.severeContrastCount) flags.push(`严重低对比x${e.severeContrastCount}`);
  else if (e.lowContrastCount) flags.push(`低对比x${e.lowContrastCount}`);
  if (e.firstViewportFill != null && e.firstViewportFill < 25) flags.push(`首屏空(${e.firstViewportFill}%填充)`);
  if (e.maxGap > 220) flags.push(`大空隙${e.maxGap}px@${e.maxGapAt}`);
  if (e.device === "desktop" && e.contentWidthRatio != null && e.contentWidthRatio < 45) flags.push(`内容过窄(${e.contentWidthRatio}%)`);
  if (e.errors && e.errors.length) flags.push(`JS错误x${e.errors.length}`);
  if (flags.length) {
    console.log(`[${e.device}/${e.theme}] ${e.app} / ${e.label}: ${flags.join(", ")}`);
  }
}
console.log("\n截图与完整 report.json 位于:", OUT);
console.log("总页面数(2视口x2主题):", report.length);
