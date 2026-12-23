// 主题管理：亮/暗色切换。
// 首次按 localStorage.theme（用户手动覆盖）→ 否则跟随系统 prefers-color-scheme。
// 仅当用户未手动覆盖时，跟随系统 change 自动切换。
// 用普通模块 + 极简发布订阅（Vue 2 无 Composition API 时直接用）。

const STORAGE_KEY = "theme";
const _subscribers = new Set();
let _current = "light";

function systemPrefersDark() {
  return (
    typeof window !== "undefined" &&
    window.matchMedia &&
    window.matchMedia("(prefers-color-scheme: dark)").matches
  );
}

function storedTheme() {
  try {
    return localStorage.getItem(STORAGE_KEY);
  } catch (e) {
    return null;
  }
}

function _apply(theme) {
  _current = theme;
  document.documentElement.dataset.theme = theme;
  _subscribers.forEach((fn) => fn(theme));
}

function numericCssValue(value, fallback) {
  const n = Number.parseFloat(value);
  return Number.isFinite(n) ? n : fallback;
}

/** 当前主题（"light" | "dark"）。 */
export function getTheme() {
  return _current;
}

/** 初始化：读 localStorage → 系统偏好；挂载系统监听。在 main.js 启动时调一次。 */
export function initTheme() {
  const stored = storedTheme();
  const initial = stored || (systemPrefersDark() ? "dark" : "light");
  _apply(initial);

  // 系统主题变化：仅当用户未手动覆盖（无 localStorage）时跟随。
  if (window.matchMedia) {
    const mq = window.matchMedia("(prefers-color-scheme: dark)");
    const onChange = (e) => {
      if (!storedTheme()) _apply(e.matches ? "dark" : "light");
    };
    if (mq.addEventListener) mq.addEventListener("change", onChange);
    else if (mq.addListener) mq.addListener(onChange);
  }
  return initial;
}

/** 手动设置主题并持久化（标记为用户覆盖）。 */
export function setTheme(theme) {
  try {
    localStorage.setItem(STORAGE_KEY, theme);
  } catch (e) {
    /* ignore */
  }
  _apply(theme);
}

/** 切换亮/暗。 */
export function toggleTheme() {
  setTheme(_current === "dark" ? "light" : "dark");
}

/** 订阅主题变化，返回取消订阅函数。 */
export function onThemeChange(fn) {
  _subscribers.add(fn);
  return () => _subscribers.delete(fn);
}

/**
 * 从当前 :root CSS 变量解析出地图所需颜色（供 Three 使用）。
 * 在 setTheme 之后调用，确保 data-theme 已切换、computed 已更新。
 */
export function readMapColors() {
  const cs = getComputedStyle(document.documentElement);
  const v = (name, fallback) => (cs.getPropertyValue(name).trim() || fallback);
  const n = (name, fallback) => numericCssValue(cs.getPropertyValue(name), fallback);
  return {
    ink: v("--ink", "#173321"),
    paper: v("--paper", "#f1f5e8"),
    accent: v("--pencil", "#007b23"),
    fill: v("--map-fill", "#73b85c"),
    projectFill: v("--map-project-fill", "#a5d9bd"),
    border: v("--map-border", "#007b23"),
    particle: v("--map-particle", "#b9dba6"),
    activityLow: v("--map-activity-low", "#addf95"),
    activityMid: v("--map-activity-mid", "#3f9d57"),
    activityHigh: v("--map-activity-high", "#075b34"),
    activityAlpha: n("--map-activity-alpha", 0.92),
    inactiveAlpha: n("--map-inactive-alpha", 0.18),
    pulse: v("--map-pulse", "#4d9d6d"),
  };
}
