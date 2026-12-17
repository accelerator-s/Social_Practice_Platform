<!-- 项目审核详情：基础信息、简介、介绍正文、预期成果、行程五部分只读申报材料，加整体裁决。
     申报材料作为一个整体审核，任一部分不合格即整体驳回，驳回须填意见。 -->
<template>
  <div class="prd__main">
      <BaseBackLink class="prd__back" :to="$loc({ name: $routes.admin.projects.list })">
        {{ $t("admin.projectReviewDetail.back") }}
      </BaseBackLink>

      <BaseLoading v-if="loading" :text="$t('admin.common.loading')" />
      <ReviewLoadError v-else-if="loadError" :message="loadError" @retry="load" />

      <BaseEmpty v-else-if="!project" :text="$t('admin.projectReviewDetail.notFound')" icon="alert" />

      <template v-else>
        <HeadingSeparator :caption="captionLine" />
        <div class="prd__head">
          <h1 class="prd__title">{{ project.name }}</h1>
          <ReviewStatusTag :status="project.status" />
        </div>
        <p class="prd__owner">{{ project.owner }} · {{ project.school }} · {{ $t("admin.projectReviewDetail.submittedAt", { at: project.submittedAt }) }}</p>

        <div class="prd__layout">
          <div class="prd__content">
        <section class="prd__section">
          <h2 class="prd__sec-title">{{ $t("admin.projectReviewDetail.basicTitle") }}</h2>
          <ul class="prd__facts">
            <li class="prd__fact">
              <span class="prd__fact-label">{{ $t("admin.projectReviewDetail.fieldCategory") }}</span>
              <span>{{ categoryLabel }}</span>
            </li>
            <li class="prd__fact">
              <span class="prd__fact-label">{{ $t("admin.projectReviewDetail.fieldSchool") }}</span>
              <span>{{ project.school }}</span>
            </li>
            <li class="prd__fact">
              <span class="prd__fact-label">{{ $t("admin.projectReviewDetail.fieldRegion") }}</span>
              <span>{{ regionText }}</span>
            </li>
          </ul>
          <img v-if="project.cover" class="prd__cover" :src="project.cover" :alt="project.name" />
        </section>

        <section v-if="project.status !== 'pending'" class="prd__section">
          <h2 class="prd__sec-title">{{ $t('admin.common.decisionNote') }}</h2>
          <p class="prd__intro">{{ project.reviewNote || $t('admin.common.noNote') }}</p>
        </section>
        <section class="prd__section">
          <h2 class="prd__sec-title">{{ $t("admin.projectReviewDetail.introTitle") }}</h2>
          <p class="prd__intro">{{ project.intro }}</p>
        </section>

        <section class="prd__section">
          <h2 class="prd__sec-title">{{ $t("admin.projectReviewDetail.contentTitle") }}</h2>
          <!-- 与门户详情页同一套 Markdown 渲染。 -->
          <MarkdownView :source="project.content" />
        </section>

        <section class="prd__section">
          <h2 class="prd__sec-title">{{ $t("admin.projectReviewDetail.planTitle") }}</h2>
          <ul class="prd__plan">
            <li v-for="(o, i) in project.outcomesPlan" :key="i">{{ o }}</li>
          </ul>
        </section>

        <section class="prd__section">
          <h2 class="prd__sec-title">{{ $t("admin.projectReviewDetail.scheduleTitle") }}</h2>
          <ol class="prd__schedule">
            <li v-for="(s, i) in project.schedule" :key="i" class="prd__phase">
              <span>{{ s.phase }}</span>
              <span class="prd__date">{{ s.date }}<template v-if="s.endDate && s.endDate !== s.date"> ~ {{ s.endDate }}</template></span>
            </li>
          </ol>
        </section>

          </div>
          <aside class="prd__review-panel">

        <section v-if="project.status === 'pending'" class="prd__decide">
          <h2 class="prd__sec-title">{{ $t("admin.projectReviewDetail.decideTitle") }}</h2>
          <p class="prd__rule">{{ $t("admin.projectReviewDetail.rule") }}</p>
          <BaseTextarea
            v-model="note"
            :rows="3"
            maxlength="500"
            :invalid="noteMissing"
            :placeholder="$t('admin.projectReviewDetail.notePlaceholder')"
            @input="noteMissing = false"
          />
          <p v-if="noteMissing" class="prd__note-error" role="alert">{{ $t("admin.projectReviewDetail.noteRequired") }}</p>
          <div class="prd__actions">
            <BaseButton variant="solid" :loading="submitting" @click="decide('approved')">
              {{ $t("admin.projectReviewDetail.approve") }}
            </BaseButton>
            <BaseButton variant="outline" :loading="submitting" @click="decide('rejected')">
              {{ $t("admin.projectReviewDetail.reject") }}
            </BaseButton>
          </div>
        </section>
        <p v-else class="prd__done">{{ $t("admin.projectReviewDetail.done", { status: statusLabel }) }}</p>
          </aside>
        </div>
      </template>

    <BaseDialog :open="showResult" :title="resultTitle" size="sm" @close="onResultClose">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="onResultClose">{{ $t("admin.common.gotIt") }}</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import ReviewLoadError from "../../components/review/ReviewLoadError.vue";
import { fetchProjectReview, submitReviewDecision } from "@shared/data/review.js";
import { locationLineLabel } from "@shared/data/schema.js";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import MarkdownView from "@shared/components/markdown/MarkdownView.vue";
import BaseBackLink from "@shared/components/ui/BaseBackLink.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import BaseTextarea from "@shared/components/ui/form/BaseTextarea.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

const STATUS_LABEL_KEYS = { approved: "statusApproved", rejected: "statusRejected" };

const CATEGORY_LABEL_KEYS = {
  0: "categoryRed",
  1: "categoryTeaching",
  2: "categoryEco",
  3: "categoryTechnology",
  4: "categoryCulture",
  5: "categoryCommunity",
  6: "categoryHealth",
  7: "categoryLegal",
  8: "categoryLabor",
};

export default {
  name: "ProjectReviewDetail",
  components: {
    ReviewLoadError,
    HeadingSeparator,
    MarkdownView,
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
      project: null,
      loadError: "", loading: true,
      note: "",
      noteMissing: false,
      error: "",
      submitting: false,
      showResult: false,
      resultTitle: "",
      resultBody: "",
    };
  },
  computed: {
    statusLabel() {
      const key = STATUS_LABEL_KEYS[this.project && this.project.status];
      return key ? this.$t(`admin.projectReviewDetail.${key}`) : "";
    },
    categoryLabel() {
      if (this.project && this.project.categoryName) return this.project.categoryName;
      const key = CATEGORY_LABEL_KEYS[this.project && this.project.category];
      return this.$t(`admin.projectReviewDetail.${key || "categoryDefault"}`);
    },
    captionLine() {
      return locationLineLabel(this.project.locations, (key, params) => this.$t(key, params));
    },
    // 审核详情逐个列出全部地点，供审核员核对。
    regionText() {
      const list = this.project.locations || [];
      if (!list.length) return this.$t("common.location.unset");
      return list
        .map((location) => [location.province, location.city, location.address]
          .filter(Boolean)
          .filter((value, index, all) => all.indexOf(value) === index)
          .join(" · "))
        .join("；");
    },
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      this.loadError = "";
      try {
        this.project = await fetchProjectReview(this.$route.params.projectId);
      } catch (e) {
        this.loadError = e.message || this.$t("admin.common.loadFailed");
      } finally {
        this.loading = false;
      }
    },
    async decide(decision) {
      if (this.submitting || !this.project || this.project.status !== "pending") return;
      this.error = "";
      if (decision === "rejected" && !this.note.trim()) {
        this.noteMissing = true;
        return;
      }
      this.submitting = true;
      try {
        const confirmKey = decision === "approved" ? "approveConfirm" : "rejectConfirm";
        if (!await this.$confirm(this.$t(`admin.projectReviewDetail.${confirmKey}`, { name: this.project.name }))) return;
        this.project = await submitReviewDecision({ id: this.project.id, decision, note: this.note.trim() });
        this.resultTitle =
          decision === "approved"
            ? this.$t("admin.projectReviewDetail.resultApproved")
            : this.$t("admin.projectReviewDetail.resultRejected");
        this.resultBody =
          decision === "approved"
            ? this.$t("admin.projectReviewDetail.bodyApproved")
            : this.$t("admin.projectReviewDetail.bodyRejected");
        this.showResult = true;
      } catch (e) {
        this.error = this.$notify(e.message || this.$t("admin.projectReviewDetail.submitFailed"));
        if (e.status === 409) await this.load();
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
.prd__note-error {
  margin-top: 0.4rem;
  font-size: 0.8rem;
  color: var(--danger);
}
.prd__main {
  max-width: 68rem;
  margin: 0 auto;
  padding: var(--page-heading-gap) 2rem 4rem;
}

.prd__head {
  display: flex;
  align-items: center;
  gap: 0.7rem;
  flex-wrap: wrap;
  margin-top: 0.4rem;
}
.prd__title {
  font-weight: 700;
  font-size: clamp(1.6rem, 3.5vw, 2.2rem);
}
.prd__owner {
  font-size: 0.82rem;
  opacity: 0.65;
  margin-top: 0.5rem;
}
.prd__layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(16rem, 18rem);
  gap: 2rem;
  align-items: start;
}
.prd__content {
  min-width: 0;
}
.prd__review-panel {
  position: sticky;
  top: 2rem;
  margin-top: 1.8rem;
  padding: 1.1rem;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--surface);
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
.prd__facts {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  list-style: none;
}
.prd__fact {
  display: flex;
  gap: 0.8rem;
  font-size: 0.9rem;
}
.prd__fact-label {
  flex: 0 0 4.5rem;
  opacity: 0.6;
  font-size: 0.82rem;
  line-height: 1.7;
}
.prd__cover {
  margin-top: 0.9rem;
  max-width: 100%;
  max-height: 16rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  object-fit: cover;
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
  margin: 0;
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
  margin: 0;
  font-size: 0.88rem;
  opacity: 0.7;
}
@media (max-width: 56rem) {
  .prd__main {
    max-width: 48rem;
  }
  .prd__layout {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
  }
  .prd__review-panel {
    position: static;
  }
}
@media (max-width: 36rem) {
  .prd__main {
    padding: var(--page-heading-gap) 1rem 3rem;
  }
  .prd__phase {
    align-items: flex-start;
    flex-direction: column;
    gap: 0.2rem;
  }
  .prd__actions {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
