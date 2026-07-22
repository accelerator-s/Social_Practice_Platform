<template>
  <div class="members">
    <section v-if="canManage" class="members__controls">
      <template v-if="membershipEnabled">
        <label class="members__toggle">
          <input
            type="checkbox"
            :checked="recruitmentEnabled"
            @change="$emit('set-recruitment', $event.target.checked)"
          />
          <span>{{ $t("portal.membersPanel.recruitmentEnabled") }}</span>
        </label>

        <form class="members__invite" @submit.prevent="submitInvitation">
          <input
            v-model.trim="inviteEmail"
            type="email"
            :placeholder="$t('portal.membersPanel.invitePlaceholder')"
            required
          />
          <BaseButton type="submit" variant="outline" size="sm">
            {{ $t("portal.membersPanel.invite") }}
          </BaseButton>
        </form>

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
import StatusTag from "../shell/StatusTag.vue";

export default {
  name: "MembersPanel",
  components: { BaseButton, BaseEmpty, StatusTag },
  props: {
    members: { type: Array, default: () => [] },
    applications: { type: Array, default: () => [] },
    canManage: { type: Boolean, default: false },
    membershipEnabled: { type: Boolean, default: false },
    recruitmentEnabled: { type: Boolean, default: false },
    memberRole: { type: String, default: "" },
  },
  data() {
    return { inviteEmail: "" };
  },
  methods: {
    submitInvitation() {
      if (!this.inviteEmail) return;
      this.$emit("invite", this.inviteEmail);
      this.inviteEmail = "";
    },
  },
};
</script>

<style scoped>
.members__controls {
  padding-bottom: 1.2rem;
  margin-bottom: 1.2rem;
  border-bottom: 1px solid var(--border);
}
.members__toggle {
  display: inline-flex;
  align-items: center;
  gap: 0.55rem;
  font-size: 0.9rem;
}
.members__invite {
  display: flex;
  gap: 0.6rem;
  margin-top: 0.9rem;
}
.members__invite input {
  min-width: 0;
  flex: 1;
  padding: 0.55rem 0.7rem;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--ink);
}
.members__applications {
  margin-top: 1.2rem;
}
.members__applications h3 {
  font-size: 0.95rem;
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
  justify-content: space-between;
  gap: 1rem;
  padding: 0.75rem 0;
  border-bottom: 1px solid var(--border);
}
.members__applications span,
.members__applications p,
.members__hint {
  display: block;
  margin-top: 0.2rem;
  font-size: 0.78rem;
  opacity: 0.65;
}
.members__list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  list-style: none;
}
.members__item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  flex-wrap: wrap;
  padding: 0.8rem 1rem;
  background: color-mix(in srgb, var(--surface) 90%, transparent);
  border: 1px solid var(--border);
  border-radius: 3px;
}
.members__id {
  display: flex;
  flex-direction: column;
  margin-right: auto;
}
.members__name {
  font-size: 0.98rem;
}
.members__sid {
  font-size: 0.76rem;
  opacity: 0.55;
}
.members__actions {
  display: flex;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.members__leave {
  margin-top: 1rem;
}
</style>