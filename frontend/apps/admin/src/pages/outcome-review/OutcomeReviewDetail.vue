<!-- 成果审核详情：预览、说明、关联项目，以及审核意见与裁决。 -->
<template>
  <div class="ord__main">
      <BaseBackLink class="ord__back" :to="$loc({ name: $routes.admin.outcomes.list })">
        {{ $t("admin.outcomeReviewDetail.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />

      <BaseEmpty v-else-if="!outcome" :text="$t('admin.outcomeReviewDetail.notFound')" icon="alert" />

      <template v-else>
        <HeadingSeparator :caption="$t('admin.outcomeReviewDetail.caption')" />
        <div class="ord__head">
          <h1 class="ord__title">{{ outcome.title }}</h1>
          <ReviewStatusTag :status="outcome.type" />
          <ReviewStatusTag :status="outcome.status" />
        </div>

        <div class="ord__layout">
          <div class="ord__content">
        <div v-if="outcome.type === 'image'" class="ord__preview">
          <img :src="outcome.sourceUrl" :alt="outcome.title" />
        </div>
        <video
          v-else-if="outcome.type === 'video'"
          class="ord__video"
          :src="outcome.sourceUrl"
          :poster="outcome.cover || undefined"
          controls
          preload="metadata"
        ></video>
        <div v-else class="ord__preview" :style="coverStyle">
          <span v-if="!outcome.cover" class="ord__preview-empty">{{ $t("admin.outcomeReviewDetail.previewEmpty") }}</span>
        </div>

        <dl class="ord__meta">
          <div><dt>{{ $t("admin.outcomeReviewDetail.project") }}</dt><dd>{{ outcome.project }}</dd></div>
          <div><dt>{{ $t("admin.outcomeReviewDetail.submittedBy") }}</dt><dd>{{ outcome.submittedBy }}</dd></div>
          <div><dt>{{ $t("admin.outcomeReviewDetail.submittedAt") }}</dt><dd>{{ outcome.submittedAt }}</dd></div>
          <div v-if="outcome.sourceUrl">
            <dt>{{ $t("admin.outcomeReviewDetail.sourceUrl") }}</dt>
            <dd><a :href="outcome.sourceUrl" target="_blank" rel="noopener">{{ $t("admin.outcomeReviewDetail.viewSource") }}</a></dd>
          </div>
          <div v-if="outcome.originalFileName">
            <dt>{{ $t("admin.outcomeReviewDetail.fileName") }}</dt>
            <dd>{{ outcome.originalFileName }}</dd>
          </div>
          <div v-if="outcome.fileSize">
            <dt>{{ $t("admin.outcomeReviewDetail.fileSize") }}</dt>
            <dd>{{ formatSize(outcome.fileSize) }}</dd>
          </div>
        </dl>

        <section class="ord__section">
          <h2 class="ord__sec-title">{{ $t("admin.outcomeReviewDetail.descTitle") }}</h2>
          <p class="ord__desc">{{ outcome.description }}</p>
        </section>

        <section v-if="outcome.reviewNote" class="ord__section">
          <h2 class="ord__sec-title">{{ $t("admin.outcomeReviewDetail.historyTitle") }}</h2>
          <p class="ord__note-prev">{{ outcome.reviewNote }}</p>
        </section>

          </div>
          <aside class="ord__review-panel">

        <section v-if="outcome.status === 'pending'" class="ord__decide">
          <h2 class="ord__sec-title">{{ $t("admin.outcomeReviewDetail.decideTitle") }}</h2>
          <BaseTextarea
            v-model="note"
            :rows="3"
            maxlength="500"
            :placeholder="$t('admin.outcomeReviewDetail.notePlaceholder')"
          />
          <p v-if="error" class="ord__err">{{ error }}</p>
          <div class="ord__actions">
            <BaseButton variant="solid" :loading="submitting" @click="openApprovalConfirm">
              {{ $t("admin.outcomeReviewDetail.approve") }}
            </BaseButton>
            <BaseButton variant="outline" :loading="submitting" @click="decide('rejected')">
              {{ $t("admin.outcomeReviewDetail.reject") }}
            </BaseButton>
          </div>
        </section>
        <p v-else class="ord__done">{{ $t("admin.outcomeReviewDetail.done", { status: statusLabel }) }}</p>
          </aside>
        </div>
      </template>

    <BaseDialog
      :open="showApprovalConfirm"
      :title="$t('admin.outcomeReviewDetail.approveConfirmTitle')"
      size="sm"
      @close="closeApprovalConfirm"
    >
      <p class="ord__confirm-copy">
        {{ $t("admin.outcomeReviewDetail.approveConfirmBody", { title: outcome ? outcome.title : "" }) }}
      </p>
      <p class="ord__confirm-warning">
        {{ $t("admin.outcomeReviewDetail.approveConfirmWarning") }}
      </p>
      <p v-if="error" class="ord__err">{{ error }}</p>
      <template #footer>
        <BaseButton variant="outline" :disabled="submitting" @click="closeApprovalConfirm">
          {{ $t("admin.outcomeReviewDetail.cancelConfirm") }}
        </BaseButton>
        <BaseButton variant="solid" :loading="submitting" @click="decide('approved')">
          {{ $t("admin.outcomeReviewDetail.approveConfirmAction") }}
        </BaseButton>
      </template>
    </BaseDialog>

    <BaseDialog :open="showResult" :title="resultTitle" size="sm" @close="onResultClose">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="onResultClose">{{ $t("admin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchOutcomeReview, submitOutcomeDecision } from "@shared/data/review.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

const STATUS_LABEL_KEYS = { approved: "statusApproved", rejected: "statusRejected" };

export default {
  name: "OutcomeReviewDetail",
  components: {
    HeadingSeparator,
    BaseBackLink,
    BaseButton,
    BaseDialog,
    BaseEmpty,
    BaseLoading,
    BaseTextarea,
    ReviewStatusTag,
  },
  data() {
    return {
      outcome: null,
      loading: true,
      note: "",
      error: "",
      submitting: false,
      showApprovalConfirm: false,
      showResult: false,
      resultTitle: "",
      resultBody: "",
    };
  },
  computed: {
    statusLabel() {
      const key = STATUS_LABEL_KEYS[this.outcome && this.outcome.status];
      return key ? this.$t(`admin.outcomeReviewDetail.${key}`) : "";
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
      this.outcome = await fetchOutcomeReview(this.$route.params.outcomeId);
      this.loading = false;
    },
    async decide(decision) {
      this.error = "";
      this.submitting = true;
      try {
        await submitOutcomeDecision({ id: this.outcome.id, decision, note: this.note });
        this.outcome.status = decision;
        this.showApprovalConfirm = false;
        this.resultTitle =
          decision === "approved"
            ? this.$t("admin.outcomeReviewDetail.resultApproved")
            : this.$t("admin.outcomeReviewDetail.resultRejected");
        this.resultBody =
          decision === "approved"
            ? this.$t("admin.outcomeReviewDetail.bodyApproved")
            : this.$t("admin.outcomeReviewDetail.bodyRejected");
        this.showResult = true;
      } catch (e) {
        this.error = e.message || this.$t("admin.outcomeReviewDetail.submitFailed");
      } finally {
        this.submitting = false;
      }
    },
    openApprovalConfirm() {
      this.error = "";
      this.showApprovalConfirm = true;
    },
    closeApprovalConfirm() {
      if (this.submitting) return;
      this.showApprovalConfirm = false;
      this.error = "";
    },
    onResultClose() {
      this.showResult = false;
    },
    formatSize(bytes) {
      if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
      return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
    },
  },
};
</script>

<style scoped>
.ord__main {
  max-width: 68rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}

.ord__head {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.ord__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.ord__layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(16rem, 18rem);
  gap: 2rem;
  align-items: start;
}
.ord__content {
  min-width: 0;
}
.ord__review-panel {
  position: sticky;
  top: 2rem;
  margin-top: 1.4rem;
  padding: 1.1rem;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--surface);
}
.ord__preview {
  margin-top: 1.4rem;
  height: 18rem;
  background-color: var(--placeholder);
  background-size: cover;
  background-position: center;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
}
.ord__preview-empty {
  font-size: 0.85rem;
  color: var(--ink-secondary);
}
.ord__meta {
  margin-top: 1.4rem;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 11rem), 1fr));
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
  background: var(--surface);
}
.ord__decide {
  margin: 0;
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
  margin: 0;
  font-size: 0.88rem;
  opacity: 0.7;
}
.ord__preview img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: contain;
}
.ord__video {
  width: 100%;
  max-height: 30rem;
  margin-top: 1.4rem;
  display: block;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: #111;
}
.ord__confirm-copy { line-height: 1.7; }
.ord__confirm-warning {
  margin-top: 0.8rem;
  color: var(--danger);
  font-size: 0.86rem;
  line-height: 1.6;
}
@media (max-width: 56rem) {
  .ord__main {
    max-width: 48rem;
  }
  .ord__layout {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
  }
  .ord__review-panel {
    position: static;
  }
}
@media (max-width: 36rem) {
  .ord__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .ord__preview {
    height: 13rem;
  }
  .ord__actions {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
