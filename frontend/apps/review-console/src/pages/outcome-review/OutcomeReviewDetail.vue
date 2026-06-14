<!-- 成果审核详情：预览、说明、关联项目，以及审核意见与裁决。
     裁决只改内存，刷新后还原。 -->
<template>
  <div class="ord">
    <PaperBackdrop />
    <ReviewHeader />
    <main class="ord__main">
      <router-link class="ord__back" :to="{ name: 'OutcomeReviewList' }">
        返回成果审核
      </router-link>

      <BaseLoading v-if="loading" text="加载中…" />

      <BaseEmpty v-else-if="!outcome" text="未找到该成果" icon="alert" />

      <template v-else>
        <HeadingSeparator caption="REVIEW · 成果审核" />
        <div class="ord__head">
          <h1 class="ord__title">{{ outcome.title }}</h1>
          <ReviewStatusTag :status="outcome.type" />
          <ReviewStatusTag :status="outcome.status" />
        </div>

        <div class="ord__preview" :style="coverStyle">
          <span v-if="!outcome.cover" class="ord__preview-empty">暂无预览</span>
        </div>

        <dl class="ord__meta">
          <div><dt>关联项目</dt><dd>{{ outcome.project }}</dd></div>
          <div><dt>提交人</dt><dd>{{ outcome.submittedBy }}</dd></div>
          <div><dt>提交时间</dt><dd>{{ outcome.submittedAt }}</dd></div>
          <div v-if="outcome.sourceUrl">
            <dt>原始资源</dt>
            <dd><a :href="outcome.sourceUrl" target="_blank" rel="noopener">查看原件</a></dd>
          </div>
        </dl>

        <section class="ord__section">
          <h2 class="ord__sec-title">成果说明</h2>
          <p class="ord__desc">{{ outcome.description }}</p>
        </section>

        <section v-if="outcome.reviewNote" class="ord__section">
          <h2 class="ord__sec-title">历史审核意见</h2>
          <p class="ord__note-prev">{{ outcome.reviewNote }}</p>
        </section>

        <section v-if="outcome.status === 'pending'" class="ord__decide">
          <h2 class="ord__sec-title">审核裁决</h2>
          <BaseTextarea
            v-model="note"
            :rows="3"
            placeholder="审核意见（驳回时必填，通过可选）"
          />
          <p v-if="error" class="ord__err">{{ error }}</p>
          <div class="ord__actions">
            <BaseButton variant="solid" :loading="submitting" @click="decide('approved')">
              通过
            </BaseButton>
            <BaseButton variant="outline" :loading="submitting" @click="decide('rejected')">
              驳回
            </BaseButton>
          </div>
        </section>
        <p v-else class="ord__done">该成果已审核完成（{{ statusLabel }}），仅供查看。</p>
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
import { fetchOutcomeReview, submitReviewDecision } from "@shared/data/review.js";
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
  name: "OutcomeReviewDetail",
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
      outcome: null,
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
      return STATUS_LABELS[this.outcome && this.outcome.status] || "";
    },
    coverStyle() {
      return this.outcome && this.outcome.cover
        ? { backgroundImage: `url(${this.outcome.cover})` }
        : {};
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.outcome = await fetchOutcomeReview(this.$route.params.id);
      this.loading = false;
    },
    async decide(decision) {
      this.error = "";
      this.submitting = true;
      try {
        await submitReviewDecision({ id: this.outcome.id, decision, note: this.note });
        this.outcome.status = decision;
        this.resultTitle = decision === "approved" ? "已通过" : "已驳回";
        this.resultBody =
          decision === "approved"
            ? "成果已通过审核（模拟，未真正落库）。"
            : "成果已驳回（模拟，未真正落库）。";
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
.ord {
  position: relative;
  min-height: 100%;
}
.ord__main {
  position: relative;
  z-index: 1;
  max-width: 44rem;
  margin: 0 auto;
  padding: 2rem 2rem 4rem;
}
.ord__back {
  display: inline-block;
  font-size: 0.85rem;
  opacity: 0.7;
  margin-bottom: 1.4rem;
}
.ord__back:hover {
  opacity: 1;
  color: var(--pencil);
}
.ord__head {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.ord__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.ord__preview {
  margin-top: 1.4rem;
  height: 18rem;
  background-color: var(--border);
  background-size: cover;
  background-position: center;
  border: 1px solid var(--border);
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ord__preview-empty {
  font-size: 0.85rem;
  opacity: 0.5;
}
.ord__meta {
  margin-top: 1.4rem;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(11rem, 1fr));
  gap: 0.9rem;
}
.ord__meta dt {
  font-size: 0.74rem;
  opacity: 0.55;
}
.ord__meta dd {
  font-size: 0.9rem;
  margin-top: 0.2rem;
}
.ord__section {
  margin-top: 1.8rem;
  padding-top: 1.4rem;
  border-top: 1px solid var(--border);
}
.ord__sec-title {
  font-size: 1.05rem;
  margin-bottom: 0.7rem;
}
.ord__desc {
  font-size: 0.92rem;
  line-height: 1.7;
  opacity: 0.9;
}
.ord__note-prev {
  font-size: 0.9rem;
  line-height: 1.6;
  opacity: 0.85;
  padding: 0.8rem 1rem;
  border-left: 2px solid var(--danger);
  background: color-mix(in srgb, var(--surface) 90%, transparent);
}
.ord__decide {
  margin-top: 2rem;
  padding-top: 1.6rem;
  border-top: 2px solid var(--pencil);
}
.ord__err {
  font-size: 0.85rem;
  color: var(--danger);
  margin-top: 0.6rem;
}
.ord__actions {
  display: flex;
  gap: 0.8rem;
  margin-top: 1rem;
}
.ord__done {
  margin-top: 2rem;
  font-size: 0.88rem;
  opacity: 0.7;
}
</style>
