// i18n 入口 —— 当前平台仅提供中文(zh)界面文案。
import VueI18n from "vue-i18n";
import Vue from "vue";

import platform from "./zh/platform.js";

Vue.use(VueI18n);

const zh = {
  ...platform,
};

export const SUPPORTED_LOCALES = ["zh"];
export const DEFAULT_LOCALE = "zh";

export default new VueI18n({
  locale: DEFAULT_LOCALE,
  fallbackLocale: DEFAULT_LOCALE,
  messages: { zh },
});
