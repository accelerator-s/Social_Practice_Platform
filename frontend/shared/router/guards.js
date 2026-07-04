import { resolveLocale } from "@shared/router/locale-path.js";
import { rememberLocale } from "@shared/i18n/locale.js";
import { crossAppUrl } from "@shared/navigation/app-links.js";
import { isAuthenticated } from "@shared/data/account.js";
import { ROUTE } from "@shared/router/route-names.js";

// 统一的路由前置守卫：语言校验 → 登录校验 → 角色校验。
// getRole 可选（当前无角色数据，默认空，meta.roles 分支保持休眠，
// 待接入角色后即生效，不臆造 seed）。
export function registerGuards(router, { i18n, getRole = () => null } = {}) {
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
      next({ name: ROUTE.portal.forbidden, params: { locale } });
      return;
    }

    next();
  });
}
