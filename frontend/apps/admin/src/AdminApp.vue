<template>
  <ConsoleShell
    :brand-key="'admin.header.brand'"
    :home-name="$routes.admin.dashboard"
    :nav-groups="adminNav"
    :console-switch="consoleSwitch"
  >
    <router-view />
  </ConsoleShell>
</template>

<script>
import ConsoleShell from "@shared/components/console-shell/ConsoleShell.vue";
import { getRole } from "@shared/data/account.js";
import { adminNav } from "./nav.js";

export default {
  name: "AdminApp",
  components: { ConsoleShell },
  metaInfo() {
    return {
      title: this.$t("admin.app.title"),
      htmlAttrs: { lang: "zh-CN" },
    };
  },
  data() {
    return { adminNav };
  },
  computed: {
    // 超级管理员可在顶栏切换到运维控制台；普通管理员看不到。
    consoleSwitch() {
      return getRole() === "superadmin"
        ? { key: "common.console.toSuperadmin", target: "superadminHome" }
        : null;
    },
  },
};
</script>
