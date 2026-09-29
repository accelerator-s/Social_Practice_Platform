package com.sjtu.activity;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ActivityRegistrationIntegrationTest {

    private static final String PASSWORD = "123456";

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${local.server.port}")
    int port;

    @Autowired
    RegistrationRepository registrations;

    @Autowired
    ActivityRepository activities;

    @Autowired
    OutcomeRepository outcomes;

    @Autowired
    ProjectRepository projects;

    @Autowired
    ProjectMembershipRepository memberships;

    @Autowired
    UserRepository users;

    @Autowired
    AuthSessionRepository sessions;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    @Test
    void ownerPublishesActivityAndStudentRegistrationFlowsToApproval() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, student, projectId, "student@sjtu.edu.cn");

        HttpResponse<String> created = post(
            "/api/workspace/projects/" + projectId + "/activities",
            owner,
            activityPayload("宝塔山实地走访", 5)
        );
        assertThat(created.statusCode()).isEqualTo(200);
        JsonNode activity = json(created);
        assertThat(activity.get("id").asText()).isNotBlank();
        assertThat(activity.get("projectId").asText()).isEqualTo(String.valueOf(projectId));
        assertThat(activity.get("enrolled").asLong()).isEqualTo(0);
        long activityId = activity.get("id").asLong();

        // 全站活动列表与项目详情下的活动都能看到。
        JsonNode all = json(get("/api/activities", student));
        assertThat(all).hasSize(1);
        assertThat(all.get(0).get("title").asText()).isEqualTo("宝塔山实地走访");

        HttpResponse<String> registered = post(
            "/api/activities/" + activityId + "/register",
            student,
            registrationPayload("学生")
        );
        assertThat(registered.statusCode()).isEqualTo(200);
        assertThat(json(registered).get("ok").asBoolean()).isTrue();

        // 报名后名额占用即时可见（含待审）。
        JsonNode afterRegister = json(get("/api/locations/" + projectId + "/activities", student));
        assertThat(afterRegister.get(0).get("enrolled").asLong()).isEqualTo(1);
        assertThat(afterRegister.get(0).get("registrationStatus").asText()).isEqualTo("pending");

        JsonNode workspaceActivities = json(get(
            "/api/workspace/projects/" + projectId + "/activities",
            student
        ));
        assertThat(workspaceActivities.get(0).get("registrationStatus").asText()).isEqualTo("pending");

        // 负责人工作台能看到申请并且统计联动。
        JsonNode stats = json(get("/api/workspace/projects/stats", owner));
        assertThat(stats.get("pendingApplications").asLong()).isEqualTo(1);

        JsonNode mine = json(get("/api/workspace/projects/" + projectId, owner));
        JsonNode applications = mine.get("applications");
        assertThat(applications).hasSize(1);
        assertThat(applications.get(0).get("status").asText()).isEqualTo("pending");
        assertThat(applications.get(0).get("activityId").asLong()).isEqualTo(activityId);
        assertThat(applications.get(0).get("activityTitle").asText()).isEqualTo("宝塔山实地走访");
        assertThat(applications.get(0).get("studentId").asText()).isEqualTo("523030910001");
        assertThat(applications.get(0).get("contact").asText()).isEqualTo("13800000000");
        assertThat(applications.get(0).get("requestedAt").asText()).isNotBlank();
        long applicationId = applications.get(0).get("id").asLong();

        HttpResponse<String> approved = patch(
            "/api/workspace/projects/" + projectId + "/applications/" + applicationId,
            owner,
            Map.of("status", "approved")
        );
        assertThat(approved.statusCode()).isEqualTo(200);
        assertThat(json(approved).get("status").asText()).isEqualTo("approved");
        assertThat(json(approved).get("activityTitle").asText()).isEqualTo("宝塔山实地走访");

        assertThat(json(get("/api/workspace/projects/stats", owner)).get("pendingApplications").asLong()).isEqualTo(0);
    }

    @Test
    void duplicateRegistrationIsRejected() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, student, projectId, "student@sjtu.edu.cn");
        long activityId = createActivity(owner, projectId, activityPayload("重复报名测试", 0));

        assertThat(post("/api/activities/" + activityId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(200);

        HttpResponse<String> again = post(
            "/api/activities/" + activityId + "/register",
            student,
            registrationPayload("学生")
        );
        assertThat(again.statusCode()).isEqualTo(409);
        assertThat(json(again).get("error").asText()).isEqualTo("ALREADY_REGISTERED");
    }

    @Test
    void rejectedRegistrationCanBeReplacedAndSubmittedAgain() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, student, projectId, "student@sjtu.edu.cn");
        long activityId = createActivity(owner, projectId, activityPayload("可重新报名活动", 0));

        assertThat(post("/api/activities/" + activityId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(200);
        long registrationId = registrations.findByActivityIdAndUserId(
            activityId,
            users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow().getId()
        ).orElseThrow().getId();
        assertThat(patch(
            "/api/workspace/projects/" + projectId + "/applications/" + registrationId,
            owner,
            Map.of("status", "rejected")
        ).statusCode()).isEqualTo(200);

        Map<String, Object> replacement = new HashMap<>(registrationPayload("新姓名"));
        replacement.put("contact", "13900000000");
        replacement.put("note", "重新提交");
        assertThat(post("/api/activities/" + activityId + "/register", student, replacement)
            .statusCode()).isEqualTo(200);

        var reused = registrations.findById(registrationId).orElseThrow();
        assertThat(registrations.count()).isEqualTo(1);
        assertThat(reused.getStatus()).isEqualTo(RegistrationStatus.PENDING);
        assertThat(reused.getName()).isEqualTo("学生");
        assertThat(reused.getContact()).isEqualTo("13800000000");
        assertThat(reused.getDecidedAt()).isNull();
        assertThat(reused.getDecidedBy()).isNull();
    }

    @Test
    void registrationCutoffIsInclusiveAndFallsBackToStartDate() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, student, projectId, "student@sjtu.edu.cn");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));

        Map<String, Object> endingToday = activityPayload("今天结束", 0);
        endingToday.put("date", today.minusDays(1).toString());
        endingToday.put("endDate", today.toString());
        long endingTodayId = createActivity(owner, projectId, endingToday);
        assertThat(post("/api/activities/" + endingTodayId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(200);

        Map<String, Object> noEndDate = activityPayload("无结束日期", 0);
        noEndDate.put("date", today.toString());
        noEndDate.put("endDate", "");
        long noEndDateId = createActivity(owner, projectId, noEndDate);
        assertThat(post("/api/activities/" + noEndDateId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(200);

        Map<String, Object> ended = activityPayload("已经结束", 0);
        ended.put("date", today.minusDays(2).toString());
        ended.put("endDate", today.minusDays(1).toString());
        long endedId = createActivity(owner, projectId, ended);
        HttpResponse<String> response = post(
            "/api/activities/" + endedId + "/register",
            student,
            registrationPayload("学生")
        );
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("ACTIVITY_ENDED");
    }

    @Test
    void capacityCannotShrinkBelowPendingAndApprovedRegistrations() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("first@sjtu.edu.cn", "学生一", Role.STUDENT);
        createUser("second@sjtu.edu.cn", "学生二", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String first = loginCookie("first@sjtu.edu.cn");
        String second = loginCookie("second@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, first, projectId, "first@sjtu.edu.cn");
        inviteAndAccept(owner, second, projectId, "second@sjtu.edu.cn");
        long activityId = createActivity(owner, projectId, activityPayload("容量更新", 3));
        assertThat(post("/api/activities/" + activityId + "/register", first, registrationPayload("学生一"))
            .statusCode()).isEqualTo(200);
        assertThat(post("/api/activities/" + activityId + "/register", second, registrationPayload("学生二"))
            .statusCode()).isEqualTo(200);

        HttpResponse<String> response = put(
            "/api/workspace/projects/" + projectId + "/activities/" + activityId,
            owner,
            activityPayload("容量更新", 1)
        );
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("CAPACITY_BELOW_ENROLLED");
        assertThat(activities.findById(activityId).orElseThrow().getCapacity()).isEqualTo(3);
    }

    @Test
    void capacityBlocksNewRegistrationUntilRejectionFreesSeat() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("first@sjtu.edu.cn", "学生一", Role.STUDENT);
        createUser("second@sjtu.edu.cn", "学生二", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String first = loginCookie("first@sjtu.edu.cn");
        String second = loginCookie("second@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, first, projectId, "first@sjtu.edu.cn");
        inviteAndAccept(owner, second, projectId, "second@sjtu.edu.cn");
        long activityId = createActivity(owner, projectId, activityPayload("名额测试", 1));

        assertThat(post("/api/activities/" + activityId + "/register", first, registrationPayload("学生一"))
            .statusCode()).isEqualTo(200);

        HttpResponse<String> full = post(
            "/api/activities/" + activityId + "/register",
            second,
            registrationPayload("学生二")
        );
        assertThat(full.statusCode()).isEqualTo(409);
        assertThat(json(full).get("error").asText()).isEqualTo("ACTIVITY_FULL");

        // 驳回第一个申请后名额释放，第二个学生可以报上。
        JsonNode mine = json(get("/api/workspace/projects/" + projectId, owner));
        long applicationId = mine.get("applications").get(0).get("id").asLong();
        assertThat(patch(
            "/api/workspace/projects/" + projectId + "/applications/" + applicationId,
            owner,
            Map.of("status", "rejected")
        ).statusCode()).isEqualTo(200);

        assertThat(post("/api/activities/" + activityId + "/register", second, registrationPayload("学生二"))
            .statusCode()).isEqualTo(200);
    }

    @Test
    void unpublishedProjectHidesActivitiesAndBlocksRegistration() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        // 草稿项目未过审，不能创建活动。
        long draftId = createProject(owner, projectPayload());
        HttpResponse<String> draftCreate = post(
            "/api/workspace/projects/" + draftId + "/activities",
            owner,
            activityPayload("草稿活动", 0)
        );
        assertThat(draftCreate.statusCode()).isEqualTo(409);
        assertThat(json(draftCreate).get("error").asText()).isEqualTo("PROJECT_NOT_APPROVED");
        assertThat(bodyList(get("/api/activities", student))).isEmpty();
        assertThat(get("/api/locations/" + draftId + "/activities", student).statusCode()).isEqualTo(404);

        // 审核通过后可建活动；项目下线后活动回到不可见、不可报名状态。
        submitAndApprove(owner, admin, draftId);
        long activityId = createActivity(owner, draftId, activityPayload("公开活动", 0));
        assertThat(json(get("/api/activities", student))).hasSize(1);

        assertThat(put(
            "/api/admin/projects/managed/" + draftId + "/status",
            admin,
            Map.of("status", "offline")
        ).statusCode()).isEqualTo(200);

        assertThat(bodyList(get("/api/activities", student))).isEmpty();
        assertThat(post("/api/activities/" + activityId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(404);
    }

    @Test
    void activityLifecycleDrivesHasRegistrationFlag() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        assertThat(json(get("/api/locations/" + projectId, owner)).get("hasRegistration").asBoolean()).isFalse();

        long activityId = createActivity(owner, projectId, activityPayload("事实活动", 0));
        assertThat(json(get("/api/locations/" + projectId, owner)).get("hasRegistration").asBoolean()).isTrue();

        assertThat(delete("/api/workspace/projects/" + projectId + "/activities/" + activityId, owner)
            .statusCode()).isEqualTo(200);
        assertThat(json(get("/api/locations/" + projectId, owner)).get("hasRegistration").asBoolean()).isFalse();
    }

    @Test
    void ownerCrudBoundariesAreEnforced() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "外人", Role.STUDENT);
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        inviteAndAccept(owner, student, projectId, "student@sjtu.edu.cn");
        long activityId = createActivity(owner, projectId, activityPayload("边界测试", 0));

        // 未登录 401，他人项目按 404 处理避免泄露存在性。
        assertThat(get("/api/workspace/projects/" + projectId + "/activities", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/workspace/projects/" + projectId + "/activities", other).statusCode()).isEqualTo(404);
        assertThat(post("/api/workspace/projects/" + projectId + "/activities", other, activityPayload("x", 0))
            .statusCode()).isEqualTo(404);

        // 非法参数。
        Map<String, Object> badDate = activityPayload("日期非法", 0);
        badDate.put("date", "2026/08/01");
        HttpResponse<String> badDateResp = post("/api/workspace/projects/" + projectId + "/activities", owner, badDate);
        assertThat(badDateResp.statusCode()).isEqualTo(400);
        assertThat(json(badDateResp).get("error").asText()).isEqualTo("INVALID_DATE");

        Map<String, Object> reversed = activityPayload("日期倒挂", 0);
        reversed.put("endDate", "2026-07-01");
        assertThat(json(post("/api/workspace/projects/" + projectId + "/activities", owner, reversed))
            .get("error").asText()).isEqualTo("INVALID_DATE");

        Map<String, Object> negative = activityPayload("负名额", -1);
        HttpResponse<String> negativeResp = post("/api/workspace/projects/" + projectId + "/activities", owner, negative);
        assertThat(negativeResp.statusCode()).isEqualTo(400);
        assertThat(json(negativeResp).get("error").asText()).isEqualTo("INVALID_CAPACITY");

        // 地点绑定：缺失与越界都拒绝。
        Map<String, Object> noLocation = activityPayload("缺地点", 0);
        noLocation.remove("locationSeqs");
        HttpResponse<String> noLocationResp =
            post("/api/workspace/projects/" + projectId + "/activities", owner, noLocation);
        assertThat(noLocationResp.statusCode()).isEqualTo(400);
        assertThat(json(noLocationResp).get("error").asText()).isEqualTo("LOCATION_REQUIRED");

        Map<String, Object> badSeq = activityPayload("地点越界", 0);
        badSeq.put("locationSeqs", List.of(5));
        HttpResponse<String> badSeqResp =
            post("/api/workspace/projects/" + projectId + "/activities", owner, badSeq);
        assertThat(badSeqResp.statusCode()).isEqualTo(400);
        assertThat(json(badSeqResp).get("error").asText()).isEqualTo("INVALID_LOCATION");

        // 更新与删除。
        HttpResponse<String> updated = put(
            "/api/workspace/projects/" + projectId + "/activities/" + activityId,
            owner,
            activityPayload("改后标题", 3)
        );
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(json(updated).get("title").asText()).isEqualTo("改后标题");
        assertThat(json(updated).get("capacity").asInt()).isEqualTo(3);

        // 账号资料缺失时，客户端传入身份也不能绕过校验。
        User incompleteUser = users.findByEmailIgnoreCase("student@sjtu.edu.cn").orElseThrow();
        incompleteUser.setStudentId(null);
        users.saveAndFlush(incompleteUser);
        HttpResponse<String> incomplete = post(
            "/api/activities/" + activityId + "/register",
            student,
            Map.of("name", "冒用姓名", "studentId", "123456", "contact", "13811111111")
        );
        assertThat(incomplete.statusCode()).isEqualTo(400);
        assertThat(json(incomplete).get("error").asText()).isEqualTo("PROFILE_INCOMPLETE");
        incompleteUser.setStudentId("523030910001");
        users.saveAndFlush(incompleteUser);

        assertThat(post("/api/activities/" + activityId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(200);

        HttpResponse<String> cancelOtherRegistration = delete(
            "/api/activities/" + activityId + "/registration",
            other
        );
        assertThat(cancelOtherRegistration.statusCode()).isEqualTo(404);
        assertThat(json(cancelOtherRegistration).get("error").asText()).isEqualTo("REGISTRATION_NOT_FOUND");

        // 审批边界：非法裁决、重复裁决。
        long applicationId = json(get("/api/workspace/projects/" + projectId, owner))
            .get("applications").get(0).get("id").asLong();
        HttpResponse<String> badDecision = patch(
            "/api/workspace/projects/" + projectId + "/applications/" + applicationId,
            owner,
            Map.of("status", "maybe")
        );
        assertThat(badDecision.statusCode()).isEqualTo(400);
        assertThat(json(badDecision).get("error").asText()).isEqualTo("INVALID_DECISION");

        assertThat(patch(
            "/api/workspace/projects/" + projectId + "/applications/" + applicationId,
            owner,
            Map.of("status", "approved")
        ).statusCode()).isEqualTo(200);
        HttpResponse<String> decidedTwice = patch(
            "/api/workspace/projects/" + projectId + "/applications/" + applicationId,
            owner,
            Map.of("status", "rejected")
        );
        assertThat(decidedTwice.statusCode()).isEqualTo(409);
        assertThat(json(decidedTwice).get("error").asText()).isEqualTo("APPLICATION_NOT_PENDING");

        // 有待审或已通过报名时保护活动，不能删除。
        HttpResponse<String> protectedDelete = delete(
            "/api/workspace/projects/" + projectId + "/activities/" + activityId,
            owner
        );
        assertThat(protectedDelete.statusCode()).isEqualTo(409);
        assertThat(json(protectedDelete).get("error").asText())
            .isEqualTo("ACTIVITY_HAS_ACTIVE_REGISTRATIONS");
        assertThat(activities.findById(activityId).orElseThrow().getArchivedAt()).isNull();

        // 报名人主动退出后释放名额，可以重新报名；历史行复用，不重复插入。
        assertThat(delete("/api/activities/" + activityId + "/registration", student)
            .statusCode()).isEqualTo(200);
        assertThat(registrations.findById(applicationId).orElseThrow().getStatus())
            .isEqualTo(RegistrationStatus.CANCELLED);
        JsonNode afterCancel = json(get("/api/locations/" + projectId + "/activities", student));
        assertThat(afterCancel.get(0).get("enrolled").asLong()).isZero();
        assertThat(afterCancel.get(0).get("registrationStatus").isNull()).isTrue();

        assertThat(post("/api/activities/" + activityId + "/register", student, registrationPayload("学生"))
            .statusCode()).isEqualTo(200);
        assertThat(registrations.count()).isEqualTo(1);
        assertThat(delete("/api/activities/" + activityId + "/registration", student)
            .statusCode()).isEqualTo(200);

        // 仅剩取消历史时删除会归档，不破坏报名记录。
        assertThat(delete(
            "/api/workspace/projects/" + projectId + "/activities/" + activityId,
            owner
        ).statusCode()).isEqualTo(200);
        assertThat(activities.findById(activityId).orElseThrow().getArchivedAt()).isNotNull();
        assertThat(registrations.existsByActivityId(activityId)).isTrue();
        assertThat(json(get("/api/workspace/projects/" + projectId + "/activities", owner))).isEmpty();

        // 无报名的新活动可以删除。
        long removable = createActivity(owner, projectId, activityPayload("可删活动", 0));
        assertThat(delete("/api/workspace/projects/" + projectId + "/activities/" + removable, owner)
            .statusCode()).isEqualTo(200);
        assertThat(json(get("/api/workspace/projects/" + projectId + "/activities", owner))).isEmpty();
    }

    @Test
    void publicMapActivitiesAreVisibleWithoutLogin() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        var project = projects.findById(projectId).orElseThrow();
        project.setOnHomepage(true);
        projects.saveAndFlush(project);
        // 只有申报行程时没有地图活动，也不生成可报名的合成 ID。
        assertThat(json(get("/api/public/map/activities", null))).isEmpty();
        long activityId = createActivity(owner, projectId, activityPayload("公开活动", 1));
        HttpResponse<String> response = get("/api/public/map/activities", null);
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode list = json(response);
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("id").asText()).isEqualTo(String.valueOf(activityId));
        assertThat(list.get(0).get("projectId").asText()).isEqualTo(String.valueOf(projectId));
        assertThat(list.get(0).get("title").asText()).isEqualTo("公开活动");
        assertThat(list.get(0).get("locationSeqs").get(0).asInt()).isEqualTo(0);
        assertThat(list.get(0).get("capacity").asInt()).isEqualTo(1);
        assertThat(list.get(0).get("enrolled").asLong()).isZero();
        assertThat(list.get(0).get("registrationState").asText()).isEqualTo("open");
        User ownerProfile = users.findByEmailIgnoreCase("owner@sjtu.edu.cn").orElseThrow();
        ownerProfile.setPhone(null);
        users.saveAndFlush(ownerProfile);
        assertThat(post("/api/activities/" + activityId + "/register", owner, Map.of())
            .statusCode()).isEqualTo(200);
        assertThat(registrations.findByActivityIdAndUserId(activityId, ownerProfile.getId()).orElseThrow().getContact())
            .isEqualTo("owner@sjtu.edu.cn");
        JsonNode full = json(get("/api/public/map/activities", null)).get(0);
        assertThat(full.get("enrolled").asLong()).isEqualTo(1);
        assertThat(full.get("registrationState").asText()).isEqualTo("full");
        var activity = activities.findById(activityId).orElseThrow();
        activity.setStartDate(LocalDate.now(ZoneId.of("Asia/Shanghai")).minusDays(2));
        activity.setEndDate(LocalDate.now(ZoneId.of("Asia/Shanghai")).minusDays(1));
        activities.saveAndFlush(activity);
        assertThat(json(get("/api/public/map/activities", null)).get(0).get("registrationState").asText())
            .isEqualTo("ended");
        project.setOnHomepage(false);
        projects.saveAndFlush(project);
        assertThat(json(get("/api/public/map/activities", null))).isEmpty();
        project.setOnHomepage(true);
        project.setListingStatus(com.sjtu.project.domain.ProjectListingStatus.OFFLINE);
        projects.saveAndFlush(project);
        assertThat(json(get("/api/public/map/activities", null))).isEmpty();
        project.setListingStatus(com.sjtu.project.domain.ProjectListingStatus.ONLINE);
        projects.saveAndFlush(project);
        activity.setArchivedAt(java.time.Instant.now());
        activities.saveAndFlush(activity);
        assertThat(json(get("/api/public/map/activities", null))).isEmpty();
    }

    @Test
    void activityMustFitOneSchedulePeriodOnCreateAndUpdate() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        LocalDate day = LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(7);
        Map<String, Object> project = new HashMap<>(projectPayload());
        project.put("schedule", List.of(
            Map.of("phase", "阶段一", "date", day.toString(), "endDate", day.plusDays(2).toString(), "locations", List.of(0)),
            Map.of("phase", "阶段二", "date", day.plusDays(5).toString(), "endDate", day.plusDays(7).toString(), "locations", List.of(0))
        ));
        long id = createProject(owner, project);
        submitAndApprove(owner, admin, id);
        String path = "/api/workspace/projects/" + id + "/activities";
        Map<String, Object> valid = activityPayload("边界活动", 10);
        long activityId = createActivity(owner, id, valid);
        for (int[] range : new int[][] {{-1, 1}, {1, 3}, {3, 3}, {1, 6}}) {
            Map<String, Object> invalid = new HashMap<>(valid);
            invalid.put("date", day.plusDays(range[0]).toString());
            invalid.put("endDate", day.plusDays(range[1]).toString());
            HttpResponse<String> rejected = post(path, owner, invalid);
            assertThat(rejected.statusCode()).isEqualTo(400);
            assertThat(json(rejected).get("error").asText()).isEqualTo("ACTIVITY_OUTSIDE_SCHEDULE");
            assertThat(put(path + "/" + activityId, owner, invalid).statusCode()).isEqualTo(400);
        }
        assertThat(activities.findById(activityId).orElseThrow().getStartDate()).isEqualTo(day);
        Map<String, Object> single = new HashMap<>(valid);
        single.put("date", day.plusDays(7).toString());
        single.remove("endDate");
        assertThat(put(path + "/" + activityId, owner, single).statusCode()).isEqualTo(200);
    }

    private Map<String, Object> activityPayload(String title, int capacity) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        LocalDate start = LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(7);
        payload.put("date", start.toString());
        payload.put("endDate", start.plusDays(2).toString());
        payload.put("place", "延安市宝塔山");
        payload.put("capacity", capacity);
        payload.put("description", "实地走访与口述采访。");
        payload.put("locationSeqs", List.of(0));
        return payload;
    }

    private Map<String, Object> registrationPayload(String name) {
        return Map.of(
            "name", name,
            "studentId", "523030910001",
            "contact", "13800000000",
            "note", "希望参加"
        );
    }

    private long createActivity(String cookie, long projectId, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/" + projectId + "/activities", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private Map<String, Object> projectPayload() {
        return Map.of(
            "name", "满满项目",
            "summary", "走进革命圣地开展红色教育实践。",
            "locations", List.of(Map.of(
                "province", "陕西省",
                "centroid", List.of(109.49, 36.59)
            )),
            "category", 0,
            "content", "## 宝塔山\n\n![宝塔山合影](/img/tower.svg)",
            "outcomesPlan", List.of("实践报告一份"),
            "schedule", List.of(Map.of(
                "phase", "前期调研",
                "date", LocalDate.now(ZoneId.of("Asia/Shanghai")).minusDays(3).toString(),
                "endDate", LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(30).toString(),
                "locations", List.of(0)
            ))
        );
    }

    private void submitAndApprove(String owner, String admin, long id) throws Exception {
        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
    }

    private void inviteAndAccept(String owner, String member, long projectId, String email) throws Exception {
        HttpResponse<String> invitation = post(
            "/api/workspace/projects/" + projectId + "/member-invitations",
            owner,
            Map.of("email", email)
        );
        assertThat(invitation.statusCode()).isEqualTo(200);
        long membershipId = json(invitation).get("id").asLong();
        assertThat(post(
            "/api/workspace/project-invitations/" + membershipId + "/accept",
            member,
            null
        ).statusCode()).isEqualTo(200);
    }
    private long createProject(String cookie, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/submit", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private void createUser(String email, String name, Role role) {
        User user = new User();
        user.setName(name);
        user.setStudentId(email.equals("student@sjtu.edu.cn") ? "523030910001" : String.valueOf(Integer.toUnsignedLong(email.hashCode())));
        user.setPhone("13800000000");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        users.save(user);
    }

    private String loginCookie(String email) throws Exception {
        HttpResponse<String> response = post("/api/auth/login", null, Map.of("account", email, "password", PASSWORD));
        assertThat(response.statusCode()).isEqualTo(200);
        String setCookie = response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow();
        return setCookie.split(";", 2)[0];
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path).header(HttpHeaders.CONTENT_TYPE, "application/json");
        builder = payload == null
            ? builder.POST(HttpRequest.BodyPublishers.noBody())
            : builder.POST(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> patch(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .method("PATCH", HttpRequest.BodyPublishers.ofString(writeJson(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    private List<JsonNode> bodyList(HttpResponse<String> response) throws Exception {
        JsonNode node = json(response);
        return objectMapper.convertValue(node, new com.fasterxml.jackson.core.type.TypeReference<List<JsonNode>>() {});
    }

    private String writeJson(Object payload) throws Exception {
        return objectMapper.writeValueAsString(payload);
    }
}
