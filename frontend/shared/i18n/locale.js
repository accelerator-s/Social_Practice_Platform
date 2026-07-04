// 语言状态 —— 记住用户选择的界面语言，供入口重定向与语言切换按钮共用。
// 语言真正生效由路由 `/:locale` + guards 驱动；这里只负责持久化「用户偏好」。
import { SUPPORTED_LOCALES, DEFAULT_LOCALE } from "./index.js";

const STORAGE_KEY = "locale";

export function isSupportedLocale(locale) {
  return SUPPORTED_LOCALES.includes(locale);
}

export function storedLocale() {
  try {
    const v = localStorage.getItem(STORAGE_KEY);
    return isSupportedLocale(v) ? v : null;
  } catch (e) {
    return null;
  }
}

export function rememberLocale(locale) {
  if (!isSupportedLocale(locale)) return;
  try {
    localStorage.setItem(STORAGE_KEY, locale);
  } catch (e) {
    /* 隐私模式等场景忽略写入失败 */
  }
}

// 入口无 locale 段时用它决定跳向哪种语言：优先用户偏好，否则默认语言。
export function preferredLocale() {
  return storedLocale() || DEFAULT_LOCALE;
}

// 中英互切用的另一种语言（多语言时取列表里的下一个）。
export function nextLocale(current) {
  const i = SUPPORTED_LOCALES.indexOf(current);
  if (i === -1) return DEFAULT_LOCALE;
  return SUPPORTED_LOCALES[(i + 1) % SUPPORTED_LOCALES.length];
}
