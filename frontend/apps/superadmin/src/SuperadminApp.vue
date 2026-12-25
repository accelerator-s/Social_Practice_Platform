<template>
  <ConsoleShell
    :brand-key="'superadmin.header.brand'"
    :home-name="$routes.superadmin.dashboard"
    :nav-groups="superadminNav"
    :console-switch="consoleSwitch"
  >
    <router-view />
  </ConsoleShell>
</template>

<script>
import ConsoleShell from "@shared/components/console-shell/ConsoleShell.vue";
import { superadminNav } from "./nav.js";

export default {
  name: "SuperadminApp",
  components: { ConsoleShell },
  metaInfo() {
    return {
      title: this.$t("superadmin.app.title"),
      htmlAttrs: { lang: this.$i18n.locale === "en" ? "en" : "zh-CN" },
    };
  },
  data() {
    // 运维控制台仅超级管理员可达，顶栏恒展示切回审核后台的入口。
    return {
      superadminNav,
      consoleSwitch: { key: "common.console.toAdmin", target: "adminHome" },
    };
  },
};
</script>
