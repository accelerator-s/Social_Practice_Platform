<template>
  <div class="members">
    <section v-if="canManage" class="members__controls">
      <template v-if="membershipEnabled">
        <section class="members__recruitment members__card">
          <div class="members__recruitment-body">
            <div class="members__recruitment-title">
              <h3 class="members__heading"><BaseIcon name="user-plus" :size="18" />{{ $t("portal.membersPanel.recruitmentTitle") }}</h3>
              <StatusTag class="members__recruitment-tag" :status="recruitmentStatus" />
            </div>
            <div class="members__recruitment-meta">
              <span>
                {{
                  $t("portal.membersPanel.memberCapacity", {
                    n: activeMemberCount,
                    limit: memberLimit,
                  })
                }}
              </span>
              <span>{{ $t("portal.membersPanel.pendingCount", { n: applications.length }) }}</span>
            </div>
            <p class="members__recruitment-desc">{{ $t(recruitmentDescKey) }}</p>
          </div>
          <div class="members__recruitment-control">
            <BaseSwitch
              :checked="recruitmentEnabled"
              :disabled="recruitmentToggleDisabled"
              :label="$t('portal.membersPanel.recruitmentToggle')"
              @change="$emit('set-recruitment', $event)"
            />
            <span v-if="recruitmentSaving">{{ $t("portal.membersPanel.recruitmentSaving") }}</span>
          </div>
        </section>

        <form class="members__limit members__card" @submit.prevent="submitMemberLimit">
          <div class="members__limit-text">
            <label for="member-limit" class="members__heading"><BaseIcon name="sliders" :size="18" />{{ $t("portal.membersPanel.memberLimitLabel") }}</label>
            <p class="members__limit-hint">{{ $t("portal.membersPanel.memberLimitHint") }}</p>
          </div>
          <div class="members__limit-control">
            <input
              id="member-limit"
              v-model.number="memberLimitInput"
              type="number"
              min="1"
              max="500"
              step="1"
              :disabled="memberLimitSaving"
              required
            />
            <BaseButton type="submit" variant="outline" size="sm" :loading="memberLimitSaving">
              {{ $t("portal.membersPanel.memberLimitSave") }}
            </BaseButton>
          </div>
        </form>

        <div class="members__invite-section members__card">
          <h3 class="members__heading"><BaseIcon name="mail" :size="18" />{{ $t("portal.membersPanel.inviteTitle") }}</h3>
          <form class="members__invite" @submit.prevent="submitInvitation">
            <div class="members__invite-field" :class="{ 'is-invalid': inviteDomainError }">
              <input
                v-model.trim="inviteEmail"
                type="text"
                inputmode="email"
                autocomplete="off"
                :aria-label="$t('portal.membersPanel.inviteTitle')"
                :placeholder="$t('portal.membersPanel.invitePlaceholder')"
                :disabled="!hasMemberCapacity"
                @input="inviteDomainError = false"
              />
              <span v-if="!inviteEmail.includes('@')" class="members__invite-suffix">@sjtu.edu.cn</span>
            </div>
            <BaseButton type="submit" variant="outline" size="sm" :disabled="!hasMemberCapacity">
              {{ $t("portal.membersPanel.invite") }}
            </BaseButton>
          </form>
          <p v-if="inviteDomainError" class="members__capacity-warning" role="alert">
            {{ $t("portal.membersPanel.inviteDomain") }}
          </p>
          <p v-else-if="!hasMemberCapacity" class="members__capacity-warning">
            {{ $t("portal.membersPanel.capacityReached") }}
          </p>
          <p v-else-if="invitedEmail" class="members__invite-done" role="status">
            {{ $t("portal.membersPanel.invited", { email: invitedEmail }) }}
          </p>
          <p v-else class="members__invite-hint">{{ $t("portal.membersPanel.inviteHint") }}</p>
          <template v-if="invitations.length">
            <h4 class="members__invitations-title">{{ $t("portal.membersPanel.invitations") }}</h4>
            <ul class="members__invitations">
              <li v-for="invitation in invitations" :key="invitation.id">
                <div class="members__id">
                  <span class="members__name">{{ invitation.userName }}</span>
                  <span class="members__sid">{{ invitation.email }}</span>
                </div>
                <BaseButton variant="outline" size="sm" tone="danger" @click="$emit('withdraw-invitation', invitation.id)">
                  {{ $t("portal.membersPanel.withdrawInvitation") }}
                </BaseButton>
              </li>
            </ul>
          </template>
        </div>

        <div v-if="applications.length" class="members__applications members__card">
          <h3 class="members__heading"><BaseIcon name="clipboard" :size="18" />{{ $t("portal.membersPanel.applications") }}</h3>
          <ul>
            <li v-for="application in applications" :key="application.id">
              <div>
                <strong>{{ application.userName }}</strong>
                <span>{{ application.email }}</span>
                <p v-if="application.note">{{ application.note }}</p>
              </div>
              <div class="members__actions">
                <BaseButton
                  variant="solid"
                  size="sm"
                  @click="$emit('decide-application', { id: application.id, status: 'approved' })"
                >
                  {{ $t("portal.membersPanel.approve") }}
                </BaseButton>
                <BaseButton
                  variant="outline"
                  size="sm"
                  @click="$emit('decide-application', { id: application.id, status: 'rejected' })"
                >
                  {{ $t("portal.membersPanel.reject") }}
                </BaseButton>
              </div>
            </li>
          </ul>
        </div>
      </template>
      <p v-else class="members__hint members__card">{{ $t("portal.membersPanel.approvedOnly") }}</p>
    </section>

    <section class="members__directory members__card">
    <h3 v-if="members.length" class="members__section-title members__heading"><BaseIcon name="users" :size="18" />{{ $t("portal.membersPanel.members") }}</h3>
    <BaseEmpty v-if="!members.length" class="members__empty" :text="$t('portal.membersPanel.empty')" icon="users" />
    <ul v-else class="members__list">
      <li v-for="m in members" :key="m.id" class="members__item">
        <div class="members__id">
          <span class="members__name" :title="m.name">{{ m.name }}</span>
          <span v-if="m.studentId || m.email" class="members__sid">
            {{ m.studentId }}<template v-if="m.studentId && m.email"> · </template>{{ m.email }}
          </span>
        </div>
        <div class="members__tags">
          <StatusTag :status="m.role" />
          <StatusTag :status="m.status" />
        </div>
        <div v-if="canManage && m.role === 'member'" class="members__actions">
          <template v-if="m.status === 'leave_requested'">
            <BaseButton
              variant="solid"
              size="sm"
              @click="$emit('decide-leave', { id: m.membershipId, status: 'approved' })"
            >
              {{ $t("portal.membersPanel.approveLeave") }}
            </BaseButton>
            <BaseButton
              variant="outline"
              size="sm"
              @click="$emit('decide-leave', { id: m.membershipId, status: 'rejected' })"
            >
              {{ $t("portal.membersPanel.rejectLeave") }}
            </BaseButton>
          </template>
          <BaseButton
            v-else-if="m.status === 'active'"
            variant="outline"
            size="sm"
            tone="danger"
            @click="$emit('remove', m.id)"
          >
            {{ $t("portal.membersPanel.remove") }}
          </BaseButton>
        </div>
      </li>
    </ul>

    <BaseButton
      v-if="memberRole === 'member'"
      class="members__leave"
      variant="outline"
      size="sm"
      tone="danger"
      @click="$emit('request-leave')"
    >
      {{ $t("portal.membersPanel.requestLeave") }}
    </BaseButton>
    </section>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseIcon from "@shared/components/ui/BaseIcon.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseSwitch from "@shared/components/ui/BaseSwitch.vue";
import StatusTag from "../shell/StatusTag.vue";

export default {
  name: "MembersPanel",
  components: { BaseButton, BaseIcon, BaseEmpty, BaseSwitch, StatusTag },
  props: {
    members: { type: Array, default: () => [] },
    applications: { type: Array, default: () => [] },
    invitations: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
    membershipEnabled: { type: Boolean, default: false },
    recruitmentEnabled: { type: Boolean, default: false },
    listingStatus: { type: String, default: "online" },
    recruitmentSaving: { type: Boolean, default: false },
    memberLimit: { type: Number, default: 50 },
    memberLimitSaving: { type: Boolean, default: false },
    memberRole: { type: String, default: "" },
  },
  data() {
    return { inviteEmail: "", invitedEmail: "", inviteDomainError: false, memberLimitInput: this.memberLimit };
  },
  watch: {
    memberLimit(value) {
      this.memberLimitInput = value;
    },
  },
  computed: {
    activeMemberCount() {
      return this.members.filter(
        (member) => member.role === "member" && ["active", "leave_requested"].includes(member.status)
      ).length;
    },
    hasMemberCapacity() {
      return this.activeMemberCount < this.memberLimit;
    },
    recruitmentToggleDisabled() {
      return this.recruitmentSaving || (!this.recruitmentEnabled && !this.hasMemberCapacity);
    },
    recruitmentDescKey() {
      if (!this.recruitmentEnabled) return "portal.membersPanel.recruitmentClosedDescription";
      return this.listingStatus === "online"
        ? "portal.membersPanel.recruitmentOpenDescription"
        : "portal.membersPanel.recruitmentOfflineDescription";
    },
    recruitmentStatus() {
      if (!this.recruitmentEnabled) return "closed";
      return this.listingStatus === "online" ? "recruiting" : "paused";
    },
  },
  methods: {
    submitInvitation() {
      if (!this.inviteEmail || !this.hasMemberCapacity) return;
      // 只能邀请交大邮箱；只填前缀时自动补全，与登录的免后缀规则一致。
      const email = (this.inviteEmail.includes("@") ? this.inviteEmail : `${this.inviteEmail}@sjtu.edu.cn`).toLowerCase();
      if (!/^[^@\s]+@sjtu\.edu\.cn$/.test(email)) {
        this.inviteDomainError = true;
        return;
      }
      this.$emit("invite", email, (success) => {
        if (!success) return;
        this.invitedEmail = email;
        this.inviteEmail = "";
      });
    },
    submitMemberLimit() {
      const memberLimit = Number(this.memberLimitInput);
      if (!Number.isInteger(memberLimit) || memberLimit < 1 || memberLimit > 500) return;
      this.$emit("set-member-limit", memberLimit);
    },
  },
};
</script>

<style scoped>
.members__controls {
  display: grid;
  /* 成员招募和成员名额并排成两张窄卡，其余卡片通栏铺满，间距统一收窄。 */
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.5rem;
  margin-bottom: 0.5rem;
}
.members__card {
  min-width: 0;
  padding: 0.75rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.members__invite-section,
.members__applications,
.members__hint { grid-column: 1 / -1; }
.members__empty { margin-top: 0; }
.members__card h3 { margin-top: 0; }
.members__card p { overflow-wrap: anywhere; }
.members__directory { min-width: 0; }
/* 开关独占卡片右侧一列，靠 align-items 跟着卡片高度居中，不吊在标题那一行。 */
.members__recruitment {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}
.members__recruitment-body {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  min-width: 0;
}
.members__recruitment-title {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  white-space: nowrap;
}
/* 标签贴着标题，比默认 chip 收一号，避免抢过标题的视觉重量。 */
.members__recruitment-title .members__recruitment-tag {
  font-size: 0.68rem;
  padding: 0.18rem 0.5rem;
}
.members__recruitment-title h3,
.members__invite-section h3,
.members__applications h3,
.members__section-title {
  font-size: 1rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
}
.members__invite-section > p {
  margin-top: 0.55rem;
  font-size: 0.8rem;
  line-height: 1.6;
  color: var(--ink-secondary);
}
.members__recruitment-meta {
  display: flex;
  gap: 0.75rem;
  white-space: nowrap;
  overflow-x: auto;
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--pencil);
}
/* 开关靠 margin-left 顶到卡片右侧自成一块，保留中段留白，不再挤在标题行里。 */
.members__recruitment-desc {
  margin-top: 0.3rem;
  font-size: 0.78rem;
  line-height: 1.5;
  color: var(--ink-secondary);
}
.members__recruitment-control {
  margin-left: auto;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.35rem;
}
.members__recruitment-control > span {
  font-size: 0.75rem;
  color: var(--ink-secondary);
}
/* 标题和提示摞成左列，数字框加保存按钮作为右列整体跟着卡片高度居中。 */
.members__limit {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.7rem;
}
.members__limit-text {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  min-width: 0;
}
.members__limit-hint {
  margin: 0;
  font-size: 0.78rem;
  line-height: 1.5;
  color: var(--ink-secondary);
}
.members__limit label {
  margin: 0;
  font-size: 0.95rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
}
.members__limit-control {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.members__limit input {
  /* 数字框只留够三位数加原生步进箭头，别在数字和箭头之间留大片空白。 */
  flex: none;
  width: 4.25rem;
  min-width: 0;
  height: 2.25rem;
  padding: 0.42rem 0.65rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  color: var(--ink);
  font: inherit;
  font-size: 0.875rem;
}
.members__limit input:focus {
  outline: none;
  border-color: var(--pencil);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--pencil) 15%, transparent);
}
.members__capacity-warning {
  margin-top: 0.55rem;
  color: var(--danger);
  font-size: 0.78rem;
}
.members__invite {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  margin-top: 0.9rem;
}
.members__invite-field {
  position: relative;
  flex: 1;
  min-width: 0;
  display: flex;
}
.members__invite-suffix {
  position: absolute;
  right: 0.75rem;
  top: 50%;
  transform: translateY(-50%);
  font-size: 0.85rem;
  color: var(--ink-secondary);
  pointer-events: none;
}
.members__invite-field.is-invalid input { border-color: var(--danger); }
.members__invite input {
  min-width: 0;
  flex: 1;
  height: 2.25rem;
  padding: 0.42rem 6.5rem 0.42rem 0.75rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  color: var(--ink);
  font: inherit;
  font-size: 0.875rem;
}
.members__invite-section > p.members__invite-done { color: var(--pencil); }
.members__invitations-title {
  margin: 0.9rem 0 0.2rem;
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--ink);
}
.members__invitations {
  margin: 0;
  padding: 0;
  list-style: none;
}
.members__invitations li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.6rem 0;
  border-bottom: 1px solid var(--border);
}
.members__invitations li:last-child { border-bottom: 0; }
.members__applications h3 {
  margin-bottom: 0.6rem;
}
.members__applications ul {
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  list-style: none;
}
.members__applications li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.75rem 0;
  border-bottom: 1px solid var(--border);
}
.members__applications strong {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--ink);
}
.members__applications span,
.members__applications p,
.members__hint {
  display: block;
  margin-top: 0.2rem;
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--ink-secondary);
}
.members__list {
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.members__section-title {
  margin-bottom: 0.75rem;
}
.members__item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.members__id {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  margin-right: auto;
}
.members__name {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 0.95rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
}
.members__sid {
  white-space: nowrap;
  overflow-x: auto;
  font-size: 0.8rem;
  color: var(--ink-secondary);
  line-height: 1.5;
}
.members__tags {
  display: flex;
  align-items: center;
  flex: none;
  gap: 0.5rem;
}
.members__actions {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.members__leave {
  margin-top: 1rem;
}
.members__heading {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.members__heading > .base-icon {
  flex: 0 0 18px;
  color: var(--ink-secondary);
}
/* 并排两张卡放不下时回到上下堆叠。 */
@media (max-width: 48rem) {
  .members__controls {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 38rem) {
  .members__invite {
    flex-direction: column;
    align-items: stretch;
  }
  .members__invite input { flex: auto; width: 100%; }
  /* 一行排不下时标题和提示独占一行，数字框与保存按钮挪到下一行铺满。 */
  .members__limit { flex-wrap: wrap; }
  .members__limit-text { flex: 1 1 100%; }
  .members__limit-control { flex: 1 1 auto; }
  .members__limit-control input { flex: 1 1 auto; width: auto; }
  .members__applications li {
    flex-direction: column;
    align-items: stretch;
  }
  .members__applications li > div { min-width: 0; overflow-wrap: anywhere; }
  .members__actions { justify-content: flex-end; }
}
</style>
