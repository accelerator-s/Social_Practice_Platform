// i18n 入口：中文(zh) + 英文(en)。文案按域拆到 zh/ 与 en/，此处按语言合并。
import VueI18n from "vue-i18n";
import Vue from "vue";

import zhCommon from "./zh/common.js";
import zhPortal from "./zh/portal.js";
import zhAdmin from "./zh/admin.js";
import zhSuperadmin from "./zh/superadmin.js";
import zhAuth from "./zh/auth.js";

import enCommon from "./en/common.js";
import enPortal from "./en/portal.js";
import enAdmin from "./en/admin.js";
import enSuperadmin from "./en/superadmin.js";
import enAuth from "./en/auth.js";

import zhOutcomes from "./zh/outcomes.js";
import enOutcomes from "./en/outcomes.js";

Vue.use(VueI18n);

// 各域顶层键互不重叠，浅合并即可。
const zh = { ...zhCommon, ...zhPortal, ...zhAdmin, ...zhSuperadmin, ...zhAuth, ...zhOutcomes };
const en = { ...enCommon, ...enPortal, ...enAdmin, ...enSuperadmin, ...enAuth, ...enOutcomes };

export const SUPPORTED_LOCALES = ["zh", "en"];
export const DEFAULT_LOCALE = "zh";

export default new VueI18n({
  locale: DEFAULT_LOCALE,
  fallbackLocale: DEFAULT_LOCALE,
  messages: { zh, en },
  silentFallbackWarn: true,
});
