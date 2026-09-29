<template>
  <div class="members">
    <section v-if="canManage" class="members__controls">
      <template v-if="membershipEnabled">
        <div class="members__recruitment">
          <div class="members__recruitment-copy">
            <div class="members__recruitment-title">
              <h3>{{ $t("portal.membersPanel.recruitmentTitle") }}</h3>
              <StatusTag :status="recruitmentStatus" />
            </div>
            <p>{{ $t(recruitmentDescriptionKey) }}</p>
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
        </div>

        <form class="members__limit" @submit.prevent="submitMemberLimit">
          <div>
            <label for="member-limit">{{ $t("portal.membersPanel.memberLimitLabel") }}</label>
            <p>{{ $t("portal.membersPanel.memberLimitHint") }}</p>
          </div>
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
        </form>

        <div class="members__invite-section">
          <h3>{{ $t("portal.membersPanel.inviteTitle") }}</h3>
          <p>{{ $t("portal.membersPanel.inviteHint") }}</p>
          <form class="members__invite" @submit.prevent="submitInvitation">
            <input
              v-model.trim="inviteEmail"
              type="email"
              :placeholder="$t('portal.membersPanel.invitePlaceholder')"
              :disabled="!hasMemberCapacity"
              required
            />
            <BaseButton type="submit" variant="outline" size="sm" :disabled="!hasMemberCapacity">
              {{ $t("portal.membersPanel.invite") }}
            </BaseButton>
          </form>
          <p v-if="!hasMemberCapacity" class="members__capacity-warning">
            {{ $t("portal.membersPanel.capacityReached") }}
          </p>
        </div>

        <div v-if="applications.length" class="members__applications">
          <h3>{{ $t("portal.membersPanel.applications") }}</h3>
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
      <p v-else class="members__hint">{{ $t("portal.membersPanel.approvedOnly") }}</p>
    </section>

    <h3 v-if="members.length" class="members__section-title">{{ $t("portal.membersPanel.members") }}</h3>
    <BaseEmpty v-if="!members.length" :text="$t('portal.membersPanel.empty')" icon="users" />
    <ul v-else class="members__list">
      <li v-for="m in members" :key="m.id" class="members__item">
        <div class="members__id">
          <span class="members__name">{{ m.name }}</span>
          <span v-if="m.studentId" class="members__sid">{{ m.studentId }}</span>
          <span v-if="m.email" class="members__sid">{{ m.email }}</span>
        </div>
        <StatusTag :status="m.role" />
        <StatusTag :status="m.status" />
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
      @click="$emit('request-leave')"
    >
      {{ $t("portal.membersPanel.requestLeave") }}
    </BaseButton>
  </div>
</template>

<script>
import BaseButton from "@shared/components/ui/BaseButton.vue";
import BaseEmpty from "@shared/components/ui/BaseEmpty.vue";
import BaseSwitch from "@shared/components/ui/BaseSwitch.vue";
import StatusTag from "../shell/StatusTag.vue";

export default {
  name: "MembersPanel",
  components: { BaseButton, BaseEmpty, BaseSwitch, StatusTag },
  props: {
    members: { type: Array, default: () => [] },
    applications: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
    membershipEnabled: { type: Boolean, default: false },
    recruitmentEnabled: { type: Boolean, default: false },
    listingStatus: { type: String, default: "online" },
    recruitmentSaving: { type: Boolean, default: false },
    recruitmentError: { type: String, default: "" },
    memberLimit: { type: Number, default: 50 },
    memberLimitSaving: { type: Boolean, default: false },
    memberLimitError: { type: String, default: "" },
    memberRole: { type: String, default: "" },
  },
  data() {
    return { inviteEmail: "", memberLimitInput: this.memberLimit };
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
    recruitmentStatus() {
      if (!this.recruitmentEnabled) return "closed";
      return this.listingStatus === "online" ? "recruiting" : "paused";
    },
    recruitmentDescriptionKey() {
      if (!this.recruitmentEnabled) return "portal.membersPanel.recruitmentClosedDescription";
      return this.listingStatus === "online"
        ? "portal.membersPanel.recruitmentOpenDescription"
        : "portal.membersPanel.recruitmentOfflineDescription";
    },
  },
  methods: {
    submitInvitation() {
      if (!this.inviteEmail || !this.hasMemberCapacity) return;
      const email = this.inviteEmail;
      this.$emit("invite", email, (success) => {
        if (success && this.inviteEmail === email) this.inviteEmail = "";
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
  padding-bottom: 1.5rem;
  margin-bottom: 1.5rem;
  border-bottom: 1px solid var(--border);
}
.members__recruitment {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1.5rem;
  padding-bottom: 1.2rem;
  border-bottom: 1px solid var(--border);
}
.members__recruitment-copy {
  min-width: 0;
}
.members__recruitment-title {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  flex-wrap: wrap;
}
.members__recruitment-title h3,
.members__invite-section h3,
.members__applications h3,
.members__section-title {
  font-size: 1.05rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
}
.members__recruitment-copy > p,
.members__invite-section > p {
  margin-top: 0.35rem;
  font-size: 0.875rem;
  line-height: 1.6;
  color: var(--ink-secondary);
}
.members__recruitment-meta {
  display: flex;
  gap: 0.5rem 1rem;
  flex-wrap: wrap;
  margin-top: 0.65rem;
  font-size: 0.8rem;
  color: var(--pencil);
}
.members__recruitment-control {
  min-width: 4.8rem;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.35rem;
}
.members__recruitment-control > span {
  font-size: 0.75rem;
  color: var(--ink-secondary);
}
.members__error {
  margin-top: 0.65rem;
  color: var(--danger);
  font-size: 0.85rem;
}
.members__limit {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 5.5rem auto;
  align-items: end;
  gap: 0.7rem;
  padding-top: 1.2rem;
}
.members__limit label {
  display: block;
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--ink);
}
.members__limit p {
  margin-top: 0.25rem;
  font-size: 0.8rem;
  line-height: 1.5;
  color: var(--ink-secondary);
}
.members__limit input {
  width: 100%;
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
.members__invite-section {
  padding-top: 1.2rem;
}
.members__invite {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  margin-top: 0.9rem;
}
.members__invite input {
  min-width: 0;
  flex: 1;
  height: 2.25rem;
  padding: 0.42rem 0.75rem;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  color: var(--ink);
  font: inherit;
  font-size: 0.875rem;
}
.members__applications {
  margin-top: 1.4rem;
}
.members__applications h3 {
  margin-bottom: 0.6rem;
}
.members__applications ul {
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
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.members__name {
  font-size: 0.95rem;
  font-weight: 600;
  line-height: 1.5;
  color: var(--ink);
}
.members__sid {
  font-size: 0.8rem;
  color: var(--ink-secondary);
  line-height: 1.5;
}
.members__actions {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.members__leave {
  margin-top: 1rem;
}
@media (max-width: 38rem) {
  .members__recruitment {
    gap: 0.8rem;
  }
  .members__invite {
    flex-direction: column;
  }
  .members__limit {
    grid-template-columns: 1fr auto;
  }
  .members__limit > div {
    grid-column: 1 / -1;
  }
  .members__applications li {
    flex-direction: column;
  }
}
</style>
