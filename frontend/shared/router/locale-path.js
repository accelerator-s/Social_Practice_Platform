import { SUPPORTED_LOCALES, DEFAULT_LOCALE } from "@shared/i18n/index.js";

export function resolveLocale(raw) {
  return SUPPORTED_LOCALES.includes(raw) ? raw : DEFAULT_LOCALE;
}

// 给一个具名路由位置补上 locale 参数，保持当前语言不丢。
export function withLocale(location, locale) {
  return {
    ...location,
    params: { ...(location.params || {}), locale: resolveLocale(locale) },
  };
}
