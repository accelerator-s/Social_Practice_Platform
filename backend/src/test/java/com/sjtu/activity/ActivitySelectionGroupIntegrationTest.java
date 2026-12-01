package com.sjtu.activity;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.service.ActivityPolicyService;
import com.sjtu.notification.repository.NotificationRepository;
import com.sjtu.user.domain.Role;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

// 分组报名规则：恰好 / 至少 / 至多三种参加要求，以及允许一项都不参加的边界。
class ActivitySelectionGroupIntegrationTest extends ActivityApiSupport {

    private static final String GROUP = "考察点";

    @Autowired
    ActivityPolicyService policies;

    @Autowired
    NotificationRepository notifications;

    private long projectId;
    private String owner;
    private String member;
    private List<Long> activityIds = new ArrayList<>();

    private String deadline() {
        return LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(4) + "T23:59";
    }

    private void prepare(int activityCount, boolean reminder) throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("member@sjtu.edu.cn", "成员", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        owner = loginCookie("owner@sjtu.edu.cn");
        member = loginCookie("member@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, member, projectId, "member@sjtu.edu.cn");

        activityIds = new ArrayList<>();
        for (int i = 1; i <= activityCount; i++) {
            String title = "活动" + i;
            activityIds.add(createActivity(owner, projectId, reminder ? reminderPayload(title) : activityPayload(title, 5)));
        }
    }

    // 提醒开关挂在活动策略上，分组配置只会覆盖参加项数与截止时间。
    private Map<String, Object> reminderPayload(String title) {
        Map<String, Object> payload = activityPayload(title, 5);
        Map<String, Object> policy = new HashMap<>();
        policy.put("mode", "optional");
        policy.put("group", "");
        policy.put("choices", 0);
        policy.put("countMode", "");
        policy.put("reviewRequired", true);
        policy.put("registrationDeadline", deadline());
        policy.put("cancelDeadline", "");
        policy.put("startTime", "09:00");
        policy.put("deadlineReminder", true);
        policy.put("startReminder", false);
        policy.put("preventConflict", false);
        payload.put("policy", policy);
        return payload;
    }

    private HttpResponse<String> configure(int choices, String countMode) throws Exception {
        return put("/api/workspace/projects/" + projectId + "/activity-selection-group", owner, Map.of(
            "group", GROUP,
            "activityIds", activityIds,
            "choices", choices,
            "countMode", countMode,
            "registrationDeadline", deadline()
        ));
    }

    private HttpResponse<String> select(List<Long> chosen) throws Exception {
        return post("/api/locations/" + projectId + "/activity-selection", member, Map.of(
            "group", GROUP,
            "activityIds", chosen
        ));
    }

    private long activeCount() {
        return registrations.findAll().stream()
            .filter(r -> r.getStatus() == RegistrationStatus.PENDING || r.getStatus() == RegistrationStatus.APPROVED)
            .count();
    }

    private long memberId() {
        return users.findByEmailIgnoreCase("member@sjtu.edu.cn").orElseThrow().getId();
    }

    private long memberUnread() {
        return notifications.countByRecipientUserIdAndReadAtIsNull(memberId());
    }

    @Test
    void exactZeroAcceptsEmptySelection() throws Exception {
        prepare(3, false);
        assertThat(configure(0, "exact").statusCode()).isEqualTo(200);

        assertThat(select(List.of()).statusCode()).isEqualTo(200);
        assertThat(registrations.count()).isZero();
    }

    @Test
    void exactZeroRejectsPickingAnActivity() throws Exception {
        prepare(3, false);
        configure(0, "exact");

        HttpResponse<String> rejected = select(List.of(activityIds.get(0)));
        assertThat(rejected.statusCode()).isEqualTo(409);
        assertThat(json(rejected).get("error").asText()).isEqualTo("INVALID_SELECTION");
        assertThat(registrations.count()).isZero();
    }

    @Test
    void exactModeRequiresExactlyChoices() throws Exception {
        prepare(3, false);
        configure(2, "exact");

        assertThat(select(List.of(activityIds.get(0))).statusCode()).isEqualTo(409);
        assertThat(select(activityIds.subList(0, 2)).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isEqualTo(2);

        // 改选到另一组两项：未再选中的那一项作废，项数仍然合规。
        assertThat(select(List.of(activityIds.get(1), activityIds.get(2))).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isEqualTo(2);
        assertThat(registrations.findByUserIdAndActivityIdInAndStatusIn(
            memberId(),
            List.of(activityIds.get(0)),
            List.of(RegistrationStatus.CANCELLED)
        )).hasSize(1);
    }

    @Test
    void minModeRequiresAtLeastChoices() throws Exception {
        prepare(3, false);
        configure(2, "min");

        assertThat(select(List.of()).statusCode()).isEqualTo(409);
        assertThat(select(List.of(activityIds.get(0))).statusCode()).isEqualTo(409);
        assertThat(select(activityIds.subList(0, 2)).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isEqualTo(2);

        assertThat(select(activityIds).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isEqualTo(3);
    }

    @Test
    void minZeroAcceptsEmptySelection() throws Exception {
        prepare(3, false);
        assertThat(configure(0, "min").statusCode()).isEqualTo(200);

        assertThat(select(List.of()).statusCode()).isEqualTo(200);
        assertThat(registrations.count()).isZero();

        assertThat(select(List.of(activityIds.get(0))).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isEqualTo(1);
    }

    @Test
    void maxModeCapsSelectionAndAllowsEmpty() throws Exception {
        prepare(3, false);
        configure(2, "max");

        assertThat(select(activityIds).statusCode()).isEqualTo(409);
        assertThat(select(activityIds.subList(0, 2)).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isEqualTo(2);

        assertThat(select(List.of()).statusCode()).isEqualTo(200);
        assertThat(activeCount()).isZero();
    }

    @Test
    void groupConfigurationValidatesRules() throws Exception {
        prepare(3, false);

        assertThat(configure(4, "exact").statusCode()).isEqualTo(409);
        assertThat(configure(-1, "min").statusCode()).isEqualTo(409);
        HttpResponse<String> unknownMode = configure(1, "any");
        assertThat(unknownMode.statusCode()).isEqualTo(409);
        assertThat(json(unknownMode).get("error").asText()).isEqualTo("INVALID_CHOICE_GROUP");

        // 被拒绝的配置不落地，成员仍无法提交任何一项。
        assertThat(select(List.of(activityIds.get(0))).statusCode()).isEqualTo(409);
    }

    @Test
    void reminderNudgesMembersBelowMinimum() throws Exception {
        prepare(2, true);
        configure(2, "exact");
        notifications.deleteAll();

        policies.remind(activityIds.get(0), LocalDateTime.parse(deadline()).minusHours(1));

        assertThat(memberUnread()).isEqualTo(1);
    }

    @Test
    void reminderSkipsGroupsWithoutMinimum() throws Exception {
        prepare(2, true);
        configure(2, "max");
        notifications.deleteAll();

        policies.remind(activityIds.get(0), LocalDateTime.parse(deadline()).minusHours(1));
        policies.remind(activityIds.get(0), LocalDateTime.parse(deadline()).plusHours(1));

        assertThat(memberUnread()).isZero();
    }
}
