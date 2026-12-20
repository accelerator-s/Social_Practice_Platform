// 本地页面巡检：用 Playwright + Chromium 遍历路由，
// 亮/暗双主题各截一张全页图，并程序化检查：横向溢出、主题变量、空元素、对比度。
// 用法：INSPECT_EMAIL=… INSPECT_PASSWORD=… node scripts/inspect.mjs
// 凭据可选：未提供时跳过需要登录的路由，公开页照常巡检。
// 产物写入 /tmp 下 inspect-shots/ 与 stdout 的 JSON 汇总。
import assert from "node:assert/strict";
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";

const OUT = process.env.INSPECT_OUT || `/tmp/inspect-shots-${Date.now()}`;
fs.mkdirSync(OUT, { recursive: true });

const PORTAL = "http://localhost:5173";
const AUTH_COOKIE = "social-practice-auth-token";
const ROLE_COOKIE = "social-practice-role";

// 每条：app 名 + 该路由的访问 URL + 简短说明。
// {占位符} 表示详情页 id，登录后从各列表接口解析真实 id 填入，解析不到则跳过该条。
const RAW_ROUTES = [
  ["portal", `${PORTAL}/zh`, "首页(3D地图)"],
  ["portal", `${PORTAL}/zh?map=1`, "地图浏览"],
  ["portal", `${PORTAL}/zh/projects`, "项目库"],
  ["portal", `${PORTAL}/zh/projects/{projectId}`, "项目详情"],
  ["portal", `${PORTAL}/zh/projects/{projectId}/results`, "成果库"],
  // 旧报名入口按路由配置重定向到详情页的活动区，第四项写明预期落点。
  ["portal", `${PORTAL}/zh/projects/{projectId}/apply`, "活动报名", `/zh/projects/{projectId}`],
  ["unauth", "http://localhost:5173/unauth/zh/login", "登录"],
  ["unauth", "http://localhost:5173/unauth/zh/register", "注册"],
  ["unauth", "http://localhost:5173/unauth/zh/reset", "找回密码"],
  ["portal", `${PORTAL}/zh/account`, "用户中心"],
  ["portal", `${PORTAL}/zh/account/password`, "修改密码"],
  ["portal", `${PORTAL}/zh/account/edit`, "个人信息编辑"],
  ["portal", `${PORTAL}/zh/account/avatar`, "修改头像"],
  ["portal", `${PORTAL}/zh/notifications`, "通知中心"],
  ["portal", `${PORTAL}/zh/workspace/projects`, "我的项目"],
  ["portal", `${PORTAL}/zh/workspace/projects/new`, "新建项目"],
  ["portal", `${PORTAL}/zh/workspace/projects/{wsProject1}`, "项目管理1"],
  ["portal", `${PORTAL}/zh/workspace/projects/{wsProject2}`, "项目管理2"],
  ["portal", `${PORTAL}/zh/workspace/projects/{wsEditable}/edit`, "四步申报编辑"],
  ["portal", `${PORTAL}/zh/results`, "公开成果库"],
  ["portal", `${PORTAL}/zh/results/{resultId}`, "公开成果详情"],
  ["portal", `${PORTAL}/zh/404`, "404"],
  ["portal", `${PORTAL}/zh/403`, "403"],
  ["admin", "http://localhost:5173/admin/zh", "审核首页"],
  ["admin", "http://localhost:5173/admin/zh/reviews/projects", "项目审核列表"],
  ["admin", "http://localhost:5173/admin/zh/reviews/projects/{reviewProjectId}", "项目审核详情"],
  ["admin", "http://localhost:5173/admin/zh/reviews/outcomes", "成果审核列表"],
  ["admin", "http://localhost:5173/admin/zh/reviews/outcomes/{reviewOutcomeId}", "成果审核详情"],
  ["admin", "http://localhost:5173/admin/zh/records", "审核记录"],
  ["admin", "http://localhost:5173/admin/zh/manage/projects", "项目管理"],
  ["admin", "http://localhost:5173/admin/zh/map-config", "首页地图配置"],
  ["superadmin", "http://localhost:5173/superadmin/zh", "运维总览"],
  ["superadmin", "http://localhost:5173/superadmin/zh/users", "用户管理列表"],
  ["superadmin", "http://localhost:5173/superadmin/zh/admins", "管理员管理"],
  ["superadmin", "http://localhost:5173/superadmin/zh/users/{userId}", "用户详情"],
  ["superadmin", "http://localhost:5173/superadmin/zh/governance", "行为异常检测"],
  ["superadmin", "http://localhost:5173/superadmin/zh/monitoring", "流量监控"],
  ["superadmin", "http://localhost:5173/superadmin/zh/alerts", "告警中心"],
  ["superadmin", "http://localhost:5173/superadmin/zh/audit", "操作日志"],
  ["superadmin", "http://localhost:5173/superadmin/zh/stats", "运行统计"],
  // 英文抽检：确认 en 字典渲染、无缺键回退。
  ["portal", `${PORTAL}/en`, "首页(EN)"],
  ["portal", `${PORTAL}/en/projects`, "项目库(EN)"],
  ["portal", `${PORTAL}/en/projects/{projectId}`, "项目详情(EN)"],
  ["portal", `${PORTAL}/en/account`, "用户中心(EN)"],
  ["unauth", "http://localhost:5173/unauth/en/login", "登录(EN)"],
  ["admin", "http://localhost:5173/admin/en", "审核首页(EN)"],
];

const THEMES = process.env.INSPECT_THEMES
  ? process.env.INSPECT_THEMES.split(",")
  : ["light", "dark"];

// 可选：只巡检指定应用（逗号分隔），便于聚焦某控制台快速回归，例如
// INSPECT_APPS=admin,superadmin node scripts/inspect.mjs；缺省则全量。
const ONLY_APPS = process.env.INSPECT_APPS
  ? new Set(process.env.INSPECT_APPS.split(",").map((s) => s.trim()))
  : null;

// 使用登录接口签发的 cookie 访问受保护页面。
// 走 portal 的 dev 代理（5173/api），保证 cookie 的 localhost 域与页面一致。
let authCookies = null;
let role = null;
{
  const email = process.env.INSPECT_EMAIL;
  const password = process.env.INSPECT_PASSWORD;
  if (email && password) {
    const resp = await fetch(`${PORTAL}/api/auth/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ account: email, password }),
    });
    if (!resp.ok) {
      console.error(`登录失败(${resp.status})：请确认 INSPECT_EMAIL/INSPECT_PASSWORD 与后端状态。`);
      process.exit(1);
    }
    const rawSetCookies = typeof resp.headers.getSetCookie === "function"
      ? resp.headers.getSetCookie()
      : [resp.headers.get("set-cookie")].filter(Boolean);
    const tokenPair = rawSetCookies
      .map((c) => c.split(";")[0].trim())
      .find((c) => c.startsWith(`${AUTH_COOKIE}=`));
    const token = tokenPair ? tokenPair.slice(AUTH_COOKIE.length + 1) : "";
    const body = await resp.json();
    role = body && body.user ? body.user.role : null;
    if (!token || !role) {
      console.error("登录响应缺少认证 cookie 或角色信息，无法继续受保护路由巡检。");
      process.exit(1);
    }
    // role cookie 与前端 role-cache 同源：登录后由客户端按返回角色写入。
    authCookies = [
      { name: AUTH_COOKIE, value: token, domain: "localhost", path: "/" },
      { name: ROLE_COOKIE, value: role, domain: "localhost", path: "/" },
    ];
    console.log(`已登录巡检账号，角色：${role}`);
  } else {
    console.log("未提供 INSPECT_EMAIL/INSPECT_PASSWORD：跳过需登录的路由，仅巡检公开页面。");
  }
}

// 该路由需要的最低登录态：superadmin / admin(含超管) / user(任意登录) / null(公开)。
function requiredRole(app, url) {
  if (app === "superadmin") return "superadmin";
  if (app === "admin") return "admin";
  if (app === "portal") return "user";
  return null;
}

function roleSatisfies(need) {
  if (!need) return true;
  if (!role) return false;
  if (need === "user") return true;
  if (need === "admin") return role === "admin" || role === "superadmin";
  return role === need;
}

// 从列表接口获取详情页 id。
async function api(pathname) {
  const headers = authCookies
    ? { cookie: authCookies.map((c) => `${c.name}=${c.value}`).join("; ") }
    : {};
  const resp = await fetch(`${PORTAL}/api${pathname}`, { headers });
  if (!resp.ok) throw new Error(`${pathname} -> ${resp.status}`);
  return resp.json();
}

const ids = {};
const idErrors = [];
async function resolveId(key, fn) {
  try {
    const value = await fn();
    if (value != null && value !== "") ids[key] = String(value);
    else idErrors.push(key);
  } catch (e) {
    idErrors.push(`${key}(${String(e.message || e).slice(0, 60)})`);
  }
}

if (roleSatisfies("user")) {
  await resolveId("projectId", async () => (await api("/locations"))[0]?.id);
  await resolveId("resultId", async () => (await api("/results"))[0]?.id);
}
if (roleSatisfies("user")) {
  await resolveId("wsProject1", async () => (await api("/workspace/projects"))[0]?.id);
  await resolveId("wsProject2", async () => (await api("/workspace/projects"))[1]?.id);
  await resolveId("wsEditable", async () => {
    const list = await api("/workspace/projects");
    const editable = list.find((p) => p && p.reviewStatus === "rejected");
    return editable ? editable.id : null;
  });
}
if (roleSatisfies("admin")) {
  await resolveId("reviewProjectId", async () => (await api("/admin/projects/reviews"))[0]?.id);
  await resolveId("reviewOutcomeId", async () => (await api("/admin/outcomes/reviews"))[0]?.id);
}
if (roleSatisfies("superadmin")) {
  await resolveId("userId", async () => (await api("/superadmin/users?page=0&size=1")).items?.[0]?.id);
}

// 组装最终路由：登录态不满足或 id 未解析到的条目跳过，并各打一行说明。
const ROUTES = [];
for (const [app, rawUrl, label, rawExpected] of RAW_ROUTES) {
  if (ONLY_APPS && !ONLY_APPS.has(app)) continue;
  if (process.env.INSPECT_LABELS && !process.env.INSPECT_LABELS.split(",").includes(label)) continue;
  const need = requiredRole(app, rawUrl);
  if (!roleSatisfies(need)) {
    console.log(`跳过(需 ${need} 登录态): ${app} / ${label}`);
    continue;
  }
  let unresolved = null;
  const url = rawUrl.replace(/\{(\w+)\}/g, (_, key) => {
    if (ids[key]) return encodeURIComponent(ids[key]);
    unresolved = key;
    return "";
  });
  if (unresolved) {
    console.log(`跳过(未解析到真实 id ${unresolved}): ${app} / ${label}`);
    continue;
  }
  const expectedPath = rawExpected ? rawExpected.replace(/\{(\w+)\}/g, (_, key) => encodeURIComponent(ids[key] || "")) : undefined;
  ROUTES.push([app, url, label, expectedPath]);
}
if (idErrors.length) console.log("id 解析失败项:", idErrors.join(", "));

// 页面内诊断：返回排版/主题/元素完整性相关的可量化信号。
function diagnose({ layoutOnly = false } = {}) {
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
  //    宽表等内容若被 overflow-x 滚动容器裁剪，属于有意的横向滚动区，不算溢出。
  const overflowers = [];
  const vw = window.innerWidth;
  const inScrollRegion = (el) => {
    for (let p = el.parentElement; p && p !== document.body; p = p.parentElement) {
      const ox = getComputedStyle(p).overflowX;
      if (p.matches(".page-layer, .console__main, .console__body, .console")) continue;
      if ((ox === "auto" || ox === "scroll") && p.getBoundingClientRect().right <= vw + 2) return true;
    }
    return false;
  };
  document.querySelectorAll("body *").forEach((el) => {
    const r = el.getBoundingClientRect();
    if (r.width === 0 || r.height === 0) return;
    if (r.right > vw + 2 && !inScrollRegion(el)) {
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
  const textEls = layoutOnly ? [] : [...document.querySelectorAll("p, h1, h2, h3, h4, h5, a, span, li, label, button, time, dt, dd, strong, small")];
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
  const rows = layoutOnly ? 0 : Math.floor(vh / 20);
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
    crowdedPairs: (() => {
      const pairs = [];
      for (const element of document.querySelectorAll(".base-form-item, .base-card, .base-btn")) {
        const next = element.nextElementSibling;
        if (!next || !next.matches(".base-form-item, .base-card, .base-btn")) continue;
        const a = element.getBoundingClientRect(), b = next.getBoundingClientRect();
        if (!a.width || !a.height || !b.width || !b.height) continue;
        const sameRow = Math.min(a.bottom, b.bottom) > Math.max(a.top, b.top);
        const gap = sameRow ? Math.max(a.left, b.left) - Math.min(a.right, b.right) : Math.max(a.top, b.top) - Math.min(a.bottom, b.bottom);
        if (gap < 8) pairs.push({ first: element.className, second: next.className, gap: Math.round(gap) });
      }
      return pairs;
    })(),
    returnLinkGaps: (() => {
      const bar = document.querySelector(".base-topbar");
      const back = document.querySelector(".page-layer .base-back-link, .console__main .base-back-link");
      if (!bar || !back || !back.nextElementSibling) return null;
      const rect = back.getBoundingClientRect();
      return { above: Math.round(rect.top - bar.getBoundingClientRect().bottom), below: Math.round(back.nextElementSibling.getBoundingClientRect().top - rect.bottom) };
    })(),
    topGap: (() => {
      const bar = document.querySelector(".base-topbar");
      const heading = document.querySelector("main h1, .page-layer h1, .console__main h1");
      return bar && heading ? Math.round(heading.getBoundingClientRect().top - bar.getBoundingClientRect().bottom) : null;
    })(),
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

// 三种视口：桌面、平板、手机。
const DEVICES = [
  { name: "desktop", viewport: { width: 1440, height: 900 }, mobile: false },
  { name: "tablet", viewport: { width: 768, height: 1024 }, mobile: true, dpr: 2 },
  { name: "mobile", viewport: { width: 360, height: 800 }, mobile: true, dpr: 3 },
];

// 通过缩小 CSS 视口模拟浏览器缩放后的排版；不是移动端双指放大。
const ZOOMS = (process.env.INSPECT_ZOOMS || "1").split(",").map(Number);
if (ZOOMS.some((zoom) => !Number.isFinite(zoom) || zoom <= 0)) throw new Error("INSPECT_ZOOMS 必须为正数");
const reportPath = path.join(OUT, "report.json");
const report = process.env.INSPECT_RESUME && fs.existsSync(reportPath)
  ? JSON.parse(fs.readFileSync(reportPath, "utf8")).filter((entry) => entry.ok) : [];

const browser = await chromium.launch(
  process.env.INSPECT_BROWSER_EXECUTABLE
    ? { executablePath: process.env.INSPECT_BROWSER_EXECUTABLE }
    : {}
);
for (const device of DEVICES.filter((d) => !process.env.INSPECT_DEVICES
  || process.env.INSPECT_DEVICES.split(",").includes(d.name))) {
  for (const zoom of ZOOMS) {
  for (const theme of THEMES) {
    const ctx = await browser.newContext({
      viewport: { width: Math.round(device.viewport.width / zoom), height: Math.round(device.viewport.height / zoom) },
      deviceScaleFactor: (device.dpr || 1) * zoom,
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
    // 种真实登录换来的 cookie（按主机名共享、跨端口），让受 requiresAuth / roles
    // 守卫的页面以真实会话渲染；未登录时不种任何 cookie。
    if (authCookies) await ctx.addCookies(authCookies);

    const page = await ctx.newPage();
    const pageErrors = [];
    const pendingApi = new Set();
    page.on("request", (request) => { if (new URL(request.url()).pathname.startsWith("/api/")) pendingApi.add(request); });
    page.on("requestfinished", (request) => pendingApi.delete(request));
    page.on("requestfailed", (request) => pendingApi.delete(request));
    page.on("pageerror", (e) => pageErrors.push(String(e).slice(0, 200)));
    page.on("console", (m) => { if (m.type() === "error") pageErrors.push("console:" + m.text().slice(0, 160)); });

    page.on("response", (response) => {
      if (response.status() >= 400 && new URL(response.url()).pathname.startsWith("/api/")) {
        pageErrors.push(`HTTP ${response.status()} ${new URL(response.url()).pathname}`);
      }
    });

    for (const [app, url, label, expectedPath] of ROUTES) {
      if (report.some((entry) => entry.url === url && entry.theme === theme && entry.device === device.name && entry.zoom === zoom)) continue;
      const entry = { app, label, url, theme, device: device.name, zoom, ok: true, errors: [] };
      try {
        // 地图和外部服务可能持续请求；等待页面挂载后记录实际加载状态。
        const waitMode = "domcontentloaded";
        await page.goto(url, { waitUntil: waitMode, timeout: 20000 });
        await page.waitForTimeout(Number(process.env.INSPECT_SETTLE_MS || 900));
        const apiDeadline = Date.now() + 15000;
        while (pendingApi.size && Date.now() < apiDeadline) await page.waitForTimeout(100);
        if (pendingApi.size) throw new Error("接口请求超过 15 秒未完成");
        // 控制台壳先于懒加载页面出现，不能把空壳当作页面加载完成。
        const readySelector = app === "admin" || app === "superadmin"
          ? ".console__main h1:visible, .console__main .review-load-error:visible"
          : "h1:visible, .page-layer:visible, .auth-panel:visible, .auth-card:visible";
        await page.locator(readySelector).first().waitFor({ timeout: 15000 });
        entry.finalUrl = page.url();
        if (new URL(entry.finalUrl).pathname !== (expectedPath || new URL(url).pathname)) {
          throw new Error(`意外跳转: ${url} -> ${entry.finalUrl}`);
        }
        const diag = await page.evaluate(diagnose, { layoutOnly: !!process.env.INSPECT_LAYOUT_ONLY });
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
        const safe = `${app}__${label}__${device.name}__${theme}__zoom${zoom}`.replace(/[^\w\u4e00-\u9fa5]+/g, "_");
        const shot = path.join(OUT, safe + ".png");
        if (!process.env.INSPECT_SCREENSHOT_ZOOMS || process.env.INSPECT_SCREENSHOT_ZOOMS.split(",").map(Number).includes(zoom)) {
          await page.screenshot({ path: shot, fullPage: true });
          entry.shot = shot;
        }
        entry.errors = pageErrors.splice(0);
        if (entry.errors.length) entry.ok = false;
      } catch (e) {
        entry.ok = false;
        entry.errors = [String(e).slice(0, 200), ...pageErrors.splice(0)];
      }
      report.push(entry);
      fs.writeFileSync(path.join(OUT, "report.json"), JSON.stringify(report, null, 2));
      console.log(`[${device.name}/${theme}/${zoom}] ${label}: ${entry.ok ? "已检查" : "有错误"}`);
    }
    await ctx.close();
  }
}
}
// 可选的审核交互回归全部拦截接口，不会修改本地数据库里的申报材料。
if (process.env.INSPECT_REVIEW_CHECKS === "1") {
  const ctx = await browser.newContext({ viewport: { width: 1280, height: 900 } });
  const page = await ctx.newPage();
  const project = { id: "101", name: "审核回归项目", owner: "张同学", school: "测试学院", status: "pending", locations: [], outcomesPlan: [], schedule: [], content: "材料正文", intro: "项目简介" };
  const outcome = { id: "102", revision: 2, title: "审核回归成果", type: "article", project: project.name, submittedBy: "李同学", status: "pending", content: "成果正文" };
  let failProjects = true;
  let decisions = 0;
  let conflict = false;
  await page.route("**/api/**", async route => {
    const url = new URL(route.request().url()).pathname;
    const reply = (body, status = 200) => route.fulfill({ status, contentType: "application/json", body: JSON.stringify(body) });
    if (url.endsWith("/account/me")) return reply({ id: "900", role: "admin", name: "测试审核员" });
    if (url.endsWith("/unread-count")) return reply({ count: 0 });
    if (url.endsWith("/decision")) {
      decisions++;
      if (conflict) { project.status = "approved"; return reply({ message: "项目已由其他审核员处理" }, 409); }
      const body = route.request().postDataJSON();
      assert.equal(new URL(route.request().url()).searchParams.get("expected"), "2");
      Object.assign(outcome, { status: body.decision, reviewNote: body.note });
      return reply(outcome);
    }
    if (url.endsWith("/projects/reviews/101")) return reply(project);
    if (url.endsWith("/outcomes/reviews/102")) return reply(outcome);
    if (url.endsWith("/projects/reviews")) return failProjects ? reply({ message: "测试加载失败" }, 500) : reply([project]);
    if (url.endsWith("/outcomes/reviews")) return reply([outcome]);
    if (url.endsWith("/reviews/records")) return reply([{ id: "review-1", kind: "project", target: "历史项目", action: "rejected", reviewer: "测试审核员", note: "补充材料", at: "2026-12-17 12:00:00" }]);
    return reply([]);
  });
  try {
    await page.goto(PORTAL + "/admin/zh/reviews/projects");
    await page.getByText("测试加载失败", { exact: true }).waitFor();
    failProjects = false;
    await page.getByRole("button", { name: "重新加载", exact: true }).click();
    await page.locator(".prl__name").waitFor();
    await page.getByRole("searchbox").fill("不存在的名称");
    await page.waitForFunction(() => document.querySelectorAll(".prl__name").length === 0);
    await page.getByRole("searchbox").fill("测试学院");
    await page.locator(".prl__name").click();
    await page.getByRole("button", { name: "整体驳回", exact: true }).click();
    await page.locator(".prd__note-error").waitFor();
    assert.equal(decisions, 0, "空意见不得提交驳回");
    await page.locator("textarea").fill("补充材料");
    conflict = true;
    await page.getByRole("button", { name: "整体驳回", exact: true }).click();
    await page.getByRole("button", { name: "确认", exact: true }).click();
    await page.getByText("项目已由其他审核员处理", { exact: true }).waitFor();
    await page.locator(".prd__done").waitFor();
    assert.equal(decisions, 1, "冲突只能提交一次并刷新结论");
    conflict = false;
    await page.goto(PORTAL + "/admin/zh/reviews/outcomes/102");
    await page.getByRole("button", { name: "驳回", exact: true }).click();
    await page.locator(".ord__note-error").waitFor();
    assert.equal(decisions, 1);
    await page.locator("textarea").fill("需要补充成果说明");
    await page.getByRole("button", { name: "驳回", exact: true }).click();
    await page.getByRole("button", { name: "确认", exact: true }).click();
    await page.locator(".ord__done").waitFor();
    assert.equal(outcome.reviewNote, "需要补充成果说明");
    assert.equal(decisions, 2);
    await page.goto(PORTAL + "/admin/zh/records");
    await page.locator(".rec__target").waitFor();
    await page.getByRole("searchbox").fill("补充材料");
    assert.equal(await page.locator(".rec__item").count(), 1);
    await page.getByRole("searchbox").fill("无匹配意见");
    await page.waitForFunction(() => document.querySelectorAll(".rec__item").length === 0);
    console.log("审核交互回归通过：加载重试、检索、驳回校验、确认、冲突刷新和结论回显。");
  } finally {
    await ctx.close();
  }
}
await browser.close();

fs.writeFileSync(path.join(OUT, "report.json"), JSON.stringify(report, null, 2));

// 控制台精简汇总：保留脚本错误和失败请求，避免将重定向或加载失败当成通过。
console.log("\n===== 巡检汇总 =====");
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
console.log(`总页面数(${DEVICES.length}视口x${THEMES.length}主题):`, report.length);

if (report.some((entry) => !entry.ok)) process.exitCode = 1;
