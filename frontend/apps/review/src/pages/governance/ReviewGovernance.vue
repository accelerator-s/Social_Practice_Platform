<!-- 平台治理：被标记的用户与内容列表，以及处置入口。
     数据读本地 seed，处置动作只改内存，刷新后还原。 -->
<template>
  <div class="gov">
    <PaperBackdrop />
    <ReviewHeader />
    <main class="gov__main">
      <HeadingSeparator caption="REVIEW · 平台治理" />
      <h1 class="gov__title">平台治理</h1>
      <p class="gov__note">以下被标记项均为模拟数据；处置动作仅在内存生效，刷新后还原。</p>

      <BaseLoading v-if="loading" text="加载中…" />

      <template v-else>
        <section class="gov__section">
          <h2 class="gov__sec-title">被标记用户</h2>
          <BaseEmpty v-if="!users.length" text="暂无被标记用户" icon="check" />
          <ul v-else class="gov__list">
            <li v-for="u in users" :key="u.id">
              <BaseCard pad="md" radius="4px">
                <div class="gov__row">
                  <div class="gov__id">
                    <span class="gov__name">{{ u.name }}</span>
                    <span class="gov__reason">{{ u.reason }}</span>
                  </div>
                  <ReviewStatusTag :status="u.status" />
                  <BaseButton
                    v-if="u.status === 'active'"
                    variant="outline"
                    size="sm"
                    @click="dispose(u, '用户')"
                  >
                    标记处置
                  </BaseButton>
                  <span v-else class="gov__done">已处置</span>
                </div>
              </BaseCard>
            </li>
          </ul>
        </section>

        <section class="gov__section">
          <h2 class="gov__sec-title">被举报内容</h2>
          <BaseEmpty v-if="!content.length" text="暂无被举报内容" icon="check" />
          <ul v-else class="gov__list">
            <li v-for="c in content" :key="c.id">
              <BaseCard pad="md" radius="4px">
                <div class="gov__row">
                  <div class="gov__id">
                    <span class="gov__name">{{ c.title }}</span>
                    <span class="gov__reason">{{ c.reason }} · {{ c.project }}</span>
                  </div>
                  <ReviewStatusTag :status="c.status" />
                  <BaseButton
                    v-if="c.status === 'active'"
                    variant="outline"
                    size="sm"
                    @click="dispose(c, '内容')"
                  >
                    下架处置
                  </BaseButton>
                  <span v-else class="gov__done">已处置</span>
                </div>
              </BaseCard>
            </li>
          </ul>
        </section>
      </template>
    </main>

    <BaseDialog :open="showResult" title="已处置" size="sm" @close="showResult = false">
      {{ resultBody }}
      <template #footer>
        <BaseButton variant="solid" @click="showResult = false">知道了</BaseButton>
      </template>
    </BaseDialog>
  </div>
</template>

<script>
import { fetchGovernance } from "@shared/data/review.js";
import PaperBackdrop from "@shared/components/feedback/PaperBackdrop.vue";
import HeadingSeparator from "@shared/components/content-blocks/HeadingSeparator.vue";
import BaseCard from "@shared/components/ui/BaseCard.vue";
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseDialog from "@shared/components/ui/BaseDialog.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseLoading from "@shared/components/ui/BaseLoading.vue";
import ReviewHeader from "../../components/shell/ReviewHeader.vue";
import ReviewStatusTag from "../../components/shell/ReviewStatusTag.vue";

export default {
  name: "ReviewGovernance",
  components: {
    PaperBackdrop,
    HeadingSeparator,
    BaseCard,
    BaseButton,
    BaseDialog,
    BaseEmpty,
    BaseLoading,
    ReviewHeader,
    ReviewStatusTag,
  },
  data() {
    return {
      users: [],
      content: [],
      loading: true,
      showResult: false,
      resultBody: "",
    };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      this.loading = true;
      const g = await fetchGovernance();
      this.users = g.flaggedUsers;
      this.content = g.flaggedContent;
      this.loading = false;
    },
    dispose(item, kind) {
      item.status = "handled";
      this.resultBody = `已对该${kind}完成处置（模拟，未真正落库）。`;
      this.showResult = true;
    },
  },
};
</script>

<style scoped>
.gov {
  position: relative;
  min-height: 100%;
}
.gov__main {
  position: relative;
  z-index: 1;
  max-width: 52rem;
  margin: 0 auto;
  padding: 2.4rem 2rem 4rem;
}
.gov__title {
  font-family: "ShipleyRegular", serif;
  font-size: clamp(1.6rem, 3.5vw, 2.4rem);
  margin-top: 0.6rem;
}
.gov__note {
  margin-top: 0.6rem;
  font-size: 0.85rem;
  opacity: 0.6;
  line-height: 1.6;
}
.gov__section {
  margin-top: 2rem;
}
.gov__sec-title {
  font-size: 1.2rem;
  margin-bottom: 1rem;
}
.gov__list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  list-style: none;
}
.gov__row {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
}
.gov__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.gov__name {
  font-size: 1rem;
}
.gov__reason {
  font-size: 0.8rem;
  opacity: 0.6;
  margin-top: 0.2rem;
}
.gov__done {
  font-size: 0.82rem;
  opacity: 0.55;
}
</style>
