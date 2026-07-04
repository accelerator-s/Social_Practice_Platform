<!-- 权限调节区 —— 本地切换当前身份（登录态 + 角色），用于验证 admin / superadmin 控制台门禁。
     身份写入 cookie（按主机名共享、跨端口生效），切换后各应用 dev server 都能读到；showcase 为 dev 工具，文案写死。 -->
<template>
  <GallerySection
    caption="Auth & Roles"
    desc="切换当前身份后打开控制台，验证登录与角色门禁：普通用户被 admin 挡下，普通管理员进不了运维控制台。"
  >
    <div class="auth__state">
      <span class="auth__k">登录态</span>
      <BaseTag :variant="authed ? 'solid' : 'surface'">{{ authed ? "已登录" : "未登录" }}</BaseTag>
      <span class="auth__k">生效角色</span>
      <BaseTag variant="chip">{{ authed ? roleLabel : "—" }}</BaseTag>
    </div>

    <div class="row">
      <BaseButton
        v-for="id in identities"
        :key="id.value"
        :variant="id.value === current ? 'solid' : 'outline'"
        size="sm"
        @click="apply(id)"
      >
        {{ id.label }}
      </BaseButton>
    </div>

    <div class="row">
      <a class="auth__link" :href="adminUrl">打开 admin 控制台</a>
      <a class="auth__link" :href="superadminUrl">打开运维控制台</a>
    </div>
  </GallerySection>
</template>

<script>
import GallerySection from "./GallerySection.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseTag from "@shared/components/ui/BaseTag.vue";
import { isAuthenticated, getRole, setRole, setAuthToken } from "@shared/data/account.js";
import { crossAppUrl } from "@shared/navigation/app-links.js";

// 四种身份：登录态 + 角色覆盖值（role 为空表示清除覆盖）。
const IDENTITIES = [
  { value: "guest", label: "未登录", authed: false, role: null },
  { value: "user", label: "普通用户", authed: true, role: "student" },
  { value: "admin", label: "普通管理员", authed: true, role: "admin" },
  { value: "superadmin", label: "超级管理员", authed: true, role: "superadmin" },
];

const ROLE_LABELS = {
  superadmin: "超级管理员",
  admin: "普通管理员",
  student: "学生用户",
};

export default {
  name: "AuthSection",
  components: { GallerySection, BaseButton, BaseTag },
  data() {
    return {
      identities: IDENTITIES,
      authed: false,
      role: null,
      adminUrl: crossAppUrl("adminHome", { locale: "zh" }),
      superadminUrl: crossAppUrl("superadminHome", { locale: "zh" }),
    };
  },
  computed: {
    roleLabel() {
      return ROLE_LABELS[this.role] || this.role || "无角色";
    },
    // 当前身份：未登录优先，否则按生效角色匹配。
    current() {
      if (!this.authed) return "guest";
      const hit = IDENTITIES.find((i) => i.authed && i.role === this.role);
      return hit ? hit.value : "";
    },
  },
  created() {
    this.refresh();
  },
  methods: {
    refresh() {
      this.authed = isAuthenticated();
      this.role = getRole();
    },
    apply(id) {
      setAuthToken(id.authed);
      setRole(id.role);
      this.refresh();
    },
  },
};
</script>

<style scoped>
.auth__state {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  flex-wrap: wrap;
  width: 100%;
}
.auth__k {
  font-size: 0.82rem;
  letter-spacing: 0.06em;
  opacity: 0.7;
}
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.9rem;
  align-items: center;
  width: 100%;
}
.auth__link {
  font-size: 0.88rem;
  color: var(--ink);
  text-decoration: underline;
  text-underline-offset: 3px;
}
.auth__link:hover {
  color: var(--pencil);
}
</style>
