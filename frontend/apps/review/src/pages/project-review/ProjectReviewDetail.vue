<!-- 项目审核详情：简介、成员、预期成果、行程四部分只读内容，加整体裁决。
     四部分作为一个整体审核，任一部分不合格即整体驳回，驳回须填意见。
     裁决只改内存，刷新后还原。 -->
<template>
  <div class="prd">
    <PaperBackdrop />
    <ReviewHeader />
    <main class="prd__main">
      <router-link class="prd__back" :to="{ name: 'ProjectReviewList' }">
        返回项目审核
      </router-link>

      <BaseLoading v-if="loading" text="加载中…" />

      <BaseEmpty v-else-if="!project" text="未找到该项目" icon="alert" />

      <template v-else>
        <HeadingSeparator :caption="project.province" />
        <div class="prd__head">
          <h1 class="prd__title">{{ project.name }}</h1>
          <ReviewStatusTag :status="project.status" />
        </div>
        <p class="prd__owner">{{ project.owner }} · {{ project.school }} · 提交于 {{ project.submittedAt }}</p>

        <section class="prd__section">
          <h2 class="prd__sec-title">1 · 项目简介</h2>
          <p class="prd__intro">{{ project.intro }}</p>
        </section>

        <section class="prd__section">
          <h2 class="prd__sec-title">2 · 成员名单</h2>
          <ul class="prd__members">
            <li v-for="(m, i) in project.members" :key="i" class="prd__member">
              <span>{{ m.name }}</span>
              <span class="prd__member-role">{{ m.role }}</span>
            </li>
          </ul>
        </section>

        <section class="prd__section">
          <h2 class="prd__sec-title">3 · 预期成果</h2>
          <ul class="prd__plan">
            <li v-for="(o, i) in project.outcomesPlan" :key="i">{{ o }}</li>
          </ul>
        </section>

        <section class="prd__section">
          <h2 class="prd__sec-title">4 · 行程安排</h2>
          <ol class="prd__schedule">
            <li v-for="(s, i) in project.schedule" :key="i" class="prd__phase">
              <span>{{ s.phase }}</span>
              <span class="prd__date">{{ s.date }}</span>
            </li>
          </ol>
        </section>

        <section v-if="project.status === 'pending'" class="prd__decide">
          <h2 class="prd__sec-title">审核裁决</h2>
          <p class="prd__rule">四部分作为整体审核：任一部分不合格即整体驳回。驳回须填写审核意见。</p>
          <BaseTextarea
            v-model="note"
            :rows="3"
            placeholder="审核意见（驳回时必填，通过可选）"
          />
          <p v-if="error" class="prd__err">{{ error }}</p>
          <div class="prd__actions">
            <BaseButton variant="solid" :loading="submitting" @click="decide('approved')">
              整体通过
            </BaseButton>
            <BaseButton variant="outline" :loading="submitting" @click="decide('rejected')">
              整体驳回
            </BaseButton>
          </div>
        </section>
        <p v-else class="prd__done">该项目已审核完成（{{ statusLabel }}），仅供查看。</p>
      </template>
    </main>

    <BaseDialog :open="showResult" :title="resultTitle" size="sm" @close="onResultClose">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="onResultClose">知道了</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchProjectReview, submitReviewDecision } from "@shared/data/review.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import ReviewHeader from "../../components/shell/ReviewHeader.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

const STATUS_LABELS = { approved: "已通过", rejected: "已驳回" };

export default {
  name: "ProjectReviewDetail",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseButton,
    BaseDialog,
    BaseEmpty,
    BaseLoading,
    BaseTextarea,
    ReviewHeader,
    ReviewStatusTag,
  },
  data() {
    return {
      project: null,
      loading: true,
      note: "",
      error: "",
      submitting: false,
      showResult: false,
      resultTitle: "",
      resultBody: "",
    };
  },
  computed: {
    statusLabel() {
      return STATUS_LABELS[this.project && this.project.status] || "";
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.project = await fetchProjectReview(this.$route.params.id);
      this.loading = false;
    },
    async decide(decision) {
      this.error = "";
      this.submitting = true;
      try {
        await submitReviewDecision({ id: this.project.id, decision, note: this.note });
        this.project.status = decision;
        this.resultTitle = decision === "approved" ? "已整体通过" : "已整体驳回";
        this.resultBody =
          decision === "approved"
            ? "项目已通过审核（模拟，未真正落库）。"
            : "项目已整体驳回（模拟，未真正落库）。";
        this.showResult = true;
      } catch (e) {
        this.error = e.message || "提交失败，请重试";
      } finally {
        this.submitting = false;
      }
    },
    onResultClose() {
      this.showResult = false;
    },
  },
};
</script>

<style scoped>
.prd {
  position: relative;
  min-height: 100%;
}
.prd__main {
  position: relative;
  z-index: 1;
  max-width: 44rem;
  margin: 0 auto;
  padding: 2rem 2rem 4rem;
}
.prd__back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 1.4rem;
}
.prd__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.prd__head {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.prd__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.prd__owner {
  font-size: 0.82rem;
  opacity: 0.65;
  margin-top: 0.5rem;
}
.prd__section {
  margin-top: 1.8rem;
  padding-top: 1.4rem;
  border-top: 1px solid var(--border);
}
.prd__sec-title {
  font-size: 1.05rem;
  margin-bottom: 0.7rem;
}
.prd__intro {
  font-size: 0.92rem;
  line-height: 1.7;
  opacity: 0.9;
}
.prd__members {
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
  list-style: none;
}
.prd__member {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.4rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  font-size: 0.88rem;
}
.prd__member-role {
  font-size: 0.76rem;
  opacity: 0.6;
}
.prd__plan {
  padding-left: 1.2rem;
  font-size: 0.9rem;
  line-height: 1.8;
  opacity: 0.9;
}
.prd__schedule {
  list-style: none;
}
.prd__phase {
  display: flex;
  justify-content: space-between;
  padding: 0.5rem 0;
  border-bottom: 1px dashed var(--border);
  font-size: 0.9rem;
}
.prd__date {
  opacity: 0.6;
  font-size: 0.82rem;
}
.prd__decide {
  margin-top: 2rem;
  padding-top: 1.6rem;
  border-top: 2px solid var(--pencil);
}
.prd__rule {
  font-size: 0.82rem;
  opacity: 0.7;
  margin-bottom: 0.9rem;
  line-height: 1.6;
}
.prd__err {
  font-size: 0.85rem;
  color: var(--danger);
  margin-top: 0.6rem;
}
.prd__actions {
  display: flex;
  gap: 0.8rem;
  margin-top: 1rem;
}
.prd__done {
  margin-top: 2rem;
  font-size: 0.88rem;
  opacity: 0.7;
}
</style>
