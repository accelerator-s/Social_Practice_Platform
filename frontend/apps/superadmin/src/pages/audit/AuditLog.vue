<!-- 操作日志：只读的操作流水。
     数据读本地 seed，仅用于展示运维控制台布局。 -->
<template>
  <div class="aud__main">
    <HeadingSeparator :caption="$t('superadmin.audit.caption')" />
    <h1 class="aud__title">{{ $t("superadmin.audit.title") }}</h1>
    <p class="aud__note">{{ $t("superadmin.audit.note") }}</p>

    <BaseLoading v-if="loading" :text="$t('superadmin.common.loading')" />

    <template v-else>
      <BaseEmpty v-if="!logs.length" :text="$t('superadmin.audit.empty')" icon="clipboard" />
      <SuperadminTable v-else :columns="columns" :rows="logs" />
    </template>
  </div>
</template>

<script>
import { fetchAuditLogs } from "@shared/data/superadmin.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import SuperadminTable from "../../components/data-table/SuperadminTable.vue";

export default {
  name: "AuditLog",
  components: { HeadingSeparator, BaseEmpty, BaseLoading, SuperadminTable },
  data() {
    return { logs: [], loading: true };
  },
  computed: {
    columns() {
      return [
        { key: "actor", label: this.$t("superadmin.audit.colActor") },
        { key: "action", label: this.$t("superadmin.audit.colAction") },
        { key: "target", label: this.$t("superadmin.audit.colTarget") },
        { key: "at", label: this.$t("superadmin.audit.colTime") },
        { key: "ip", label: this.$t("superadmin.audit.colIp"), align: "right" },
      ];
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.logs = await fetchAuditLogs();
      this.loading = false;
    },
  },
};
</script>

<style scoped>
.aud__main {
  max-width: 60rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.aud__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.aud__note {
  margin-top: 0.6rem;
  margin-bottom: 1.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
</style>
