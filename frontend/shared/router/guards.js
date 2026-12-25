import { resolveLocale } from "@shared/router/locale-path.js";
import { rememberLocale } from "@shared/i18n/locale.js";
import { crossAppUrl } from "@shared/navigation/app-links.js";
import { isAuthenticated, needsProfileCompletion } from "@shared/data/account.js";
import { ROUTE } from "@shared/router/route-names.js";

// 统一的路由前置守卫：语言校验 → 登录校验 → 角色校验。
// getRole 读取当前角色；onForbidden 指定无权限时跳转的页面：
// 缺省走 portal 本地 403；控制台（admin/superadmin）无本地 403，注入跨应用回落。
export function registerGuards(
  router,
  { i18n, getRole = () => null, resolveCurrentUser, onForbidden, profileSetupRouteName } = {}
) {
  let currentUserPromise = null;

  function refreshCurrentUser() {
    if (!resolveCurrentUser) return Promise.resolve(null);
    if (!currentUserPromise) {
      currentUserPromise = Promise.resolve()
        .then(() => resolveCurrentUser())
        .finally(() => {
          // 只合并并发请求。切换页面时重新核验账号状态及管理员权限。
          currentUserPromise = null;
        });
    }
    return currentUserPromise;
  }

  router.beforeEach(async (to, from, next) => {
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

    const requiresUser = Boolean(to.meta.requiresAuth || to.meta.roles) && resolveCurrentUser;
    let currentUser = null;
    if (requiresUser) {
      try {
        currentUser = await refreshCurrentUser();
      } catch (error) {
        // fetchCurrentUser handles 401 by clearing the role cache and redirecting to login.
        // Other failures fail closed and leave the current route in place.
        next(false);
        return;
      }
    }

    if (to.meta.requiresAuth && !(requiresUser ? currentUser : isAuthenticated())) {
      window.location.assign(crossAppUrl("login", { locale, returnTo: to.fullPath }));
      next(false);
      return;
    }

    if (
      profileSetupRouteName
      && to.name !== profileSetupRouteName
      && needsProfileCompletion(currentUser)
    ) {
      next({ name: profileSetupRouteName, params: { locale }, query: { returnTo: to.fullPath }, replace: true });
      return;
    }

    if (to.meta.roles && !to.meta.roles.includes(currentUser ? currentUser.role : getRole())) {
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
