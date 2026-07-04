import { resolveLocale } from "@shared/router/locale-path.js";
import { rememberLocale } from "@shared/i18n/locale.js";
import { crossAppUrl } from "@shared/navigation/app-links.js";
import { isAuthenticated } from "@shared/data/account.js";
import { ROUTE } from "@shared/router/route-names.js";

// 统一的路由前置守卫：语言校验 → 登录校验 → 角色校验。
// getRole 读取当前用户角色；onForbidden 可选，越权时的落点：
// 缺省走 portal 本地 403；控制台（admin/superadmin）无本地 403，注入跨应用回落。
export function registerGuards(router, { i18n, getRole = () => null, onForbidden } = {}) {
  router.beforeEach((to, from, next) => {
    const locale = resolveLocale(to.params.locale);

    if (to.params.locale && to.params.locale !== locale && to.name) {
      next({
        name: to.name,
        params: { ...to.params, locale },
        query: to.query,
        replace: true,
      });
      return;
    }

    if (i18n && i18n.locale !== locale) i18n.locale = locale;
    rememberLocale(locale);

    if (to.meta.requiresAuth && !isAuthenticated()) {
      window.location.assign(crossAppUrl("login", { locale }));
      next(false);
      return;
    }

    if (to.meta.roles && !to.meta.roles.includes(getRole())) {
      if (onForbidden) {
        onForbidden({ locale });
        next(false);
      } else {
        next({ name: ROUTE.portal.forbidden, params: { locale } });
      }
      return;
    }

    next();
  });
}
