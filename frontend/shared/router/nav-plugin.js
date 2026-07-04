import { ROUTE } from "@shared/router/route-names.js";
import { withLocale } from "@shared/router/locale-path.js";

// 给模板注入 $routes（路由名常量）与 $loc（按当前语言补 locale 参数）。
// 用法：:to="$loc({ name: $routes.portal.projects.list })"
export default {
  install(Vue) {
    Vue.prototype.$routes = ROUTE;
    Vue.prototype.$loc = function (location) {
      return withLocale(location, this.$route && this.$route.params.locale);
    };
  },
};
