package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.activity.domain.Registration;
import com.sjtu.activity.domain.RegistrationStatus;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.notification.repository.NotificationRepository;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.ProjectMembership;
import com.sjtu.project.domain.ProjectMembershipRequestType;
import com.sjtu.project.domain.ProjectMembershipStatus;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.MultipartTestBody;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProjectMembershipIntegrationTest {

    private static final String PASSWORD = "123456";

    @TempDir
    static Path privateUploadDir;

    @DynamicPropertySource
    static void uploadProperties(DynamicPropertyRegistry registry) {
        registry.add("app.upload.private-dir", () -> privateUploadDir.toString());
    }
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Value("${local.server.port}")
    int port;

    @Autowired RegistrationRepository registrations;
    @Autowired ActivityRepository activities;
    @Autowired OutcomeRepository outcomes;
    @Autowired ProjectMembershipRepository memberships;
    @Autowired ProjectRepository projects;
    @Autowired UserRepository users;
    @Autowired AuthSessionRepository sessions;
    @Autowired NotificationRepository notifications;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        notifications.deleteAll();
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    @Test
    void applicationRespectsRecruitmentListingAndMemberPrivacy() throws Exception {
        User ownerUser = createUser("owner@sjtu.edu.cn", "Owner", Role.STUDENT, "500001");
        User memberUser = createUser("member@sjtu.edu.cn", "Member", Role.STUDENT, "500002");
        createUser("other@sjtu.edu.cn", "Other", Role.STUDENT, "500003");
        createUser("admin@sjtu.edu.cn", "Admin", Role.ADMIN, null);
        String owner = login(ownerUser.getEmail());
        String member = login(memberUser.getEmail());
        String other = login("other@sjtu.edu.cn");
        String admin = login("admin@sjtu.edu.cn");

        long projectId = approvedProject(owner, admin);
        assertThat(body(get("/api/locations/" + projectId, member))
            .get("memberRecruitmentEnabled").asBoolean()).isFalse();
        JsonNode closedState = body(get("/api/locations/" + projectId + "/membership", member));
        assertThat(closedState.get("status").asText()).isEqualTo("none");
        assertThat(closedState.get("canApply").asBoolean()).isFalse();
        assertThat(body(get("/api/locations/" + projectId + "/membership", owner))
            .get("status").asText()).isEqualTo("owner");

        HttpResponse<String> closed = post(
            "/api/locations/" + projectId + "/membership-applications",
            member,
            Map.of("note", "Join")
        );
        assertError(closed, 409, "PROJECT_NOT_RECRUITING");

        assertThat(put(
            "/api/workspace/projects/" + projectId + "/recruitment",
            member,
            Map.of("enabled", true)
        ).statusCode()).isEqualTo(404);
        assertThat(put(
            "/api/workspace/projects/" + projectId + "/recruitment",
            owner,
            Map.of("enabled", true)
        ).statusCode()).isEqualTo(200);
        JsonNode openState = body(get("/api/locations/" + projectId + "/membership", member));
        assertThat(openState.get("status").asText()).isEqualTo("none");
        assertThat(openState.get("canApply").asBoolean()).isTrue();

        HttpResponse<String> application = post(
            "/api/locations/" + projectId + "/membership-applications",
            member,
            Map.of("note", "Join")
        );
        assertThat(application.statusCode()).isEqualTo(200);
        long membershipId = body(application).get("id").asLong();
        JsonNode applicationState = body(get("/api/locations/" + projectId + "/membership", member));
        assertThat(applicationState.get("status").asText()).isEqualTo("pending");
        assertThat(applicationState.get("requestType").asText()).isEqualTo("application");
        assertThat(applicationState.get("canApply").asBoolean()).isFalse();

        JsonNode workspace = body(get("/api/workspace/projects/" + projectId, owner));
        assertThat(workspace.get("listingStatus").asText()).isEqualTo("online");
        assertThat(workspace.get("pendingMembershipApplications").asInt()).isEqualTo(1);
        assertThat(body(get("/api/workspace/projects/stats", owner))
            .get("pendingMembershipApplications").asInt()).isEqualTo(1);

        JsonNode pending = body(get(
            "/api/workspace/projects/" + projectId + "/membership-applications",
            owner
        ));
        assertThat(pending).hasSize(1);
        assertThat(pending.get(0).get("email").asText()).isEqualTo(memberUser.getEmail());

        assertThat(post(
            "/api/workspace/projects/" + projectId + "/membership-applications/" + membershipId + "/decision",
            owner,
            Map.of("status", "approved")
        ).statusCode()).isEqualTo(200);
        JsonNode activeState = body(get("/api/locations/" + projectId + "/membership", member));
        assertThat(activeState.get("status").asText()).isEqualTo("active");
        assertThat(activeState.get("canApply").asBoolean()).isFalse();

        JsonNode memberView = member(body(get("/api/workspace/projects/" + projectId, member)), memberUser.getId());
        assertThat(memberView.get("email").isNull()).isTrue();
        assertThat(memberView.get("studentId").isNull()).isTrue();

        JsonNode ownerView = member(body(get("/api/workspace/projects/" + projectId, owner)), memberUser.getId());
        assertThat(ownerView.get("email").asText()).isEqualTo(memberUser.getEmail());
        assertThat(ownerView.get("studentId").asText()).isEqualTo("500002");

        assertThat(put(
            "/api/admin/projects/managed/" + projectId + "/status",
            admin,
            Map.of("status", "offline")
        ).statusCode()).isEqualTo(200);
        assertNotification(owner, "project.listing.offline", "Membership Test");
        assertNotification(member, "project.listing.offline", "Membership Test");
        long memberUnreadAfterOffline = body(get("/api/account/notifications/unread-count", member))
            .get("count").asLong();
        assertThat(put(
            "/api/admin/projects/managed/" + projectId + "/status",
            admin,
            Map.of("status", "offline")
        ).statusCode()).isEqualTo(200);
        assertThat(body(get("/api/account/notifications/unread-count", member)).get("count").asLong())
            .isEqualTo(memberUnreadAfterOffline);
        assertThat(projects.findById(projectId).orElseThrow().isMemberRecruitmentEnabled()).isTrue();

        assertError(post(
            "/api/locations/" + projectId + "/membership-applications",
            other,
            Map.of("note", "Offline")
        ), 409, "PROJECT_NOT_RECRUITING");

        assertThat(put(
            "/api/admin/projects/managed/" + projectId + "/status",
            admin,
            Map.of("status", "online")
        ).statusCode()).isEqualTo(200);
        assertNotification(owner, "project.listing.online", "Membership Test");
        assertNotification(member, "project.listing.online", "Membership Test");
        assertNoNotification(other, "project.listing.online");
        assertThat(post(
            "/api/locations/" + projectId + "/membership-applications",
            other,
            Map.of("note", "Online again")
        ).statusCode()).isEqualTo(200);
    }

    @Test
    void invitationBypassesRecruitmentAndLeaveApprovalPreservesHistory() throws Exception {
        User ownerUser = createUser("owner@sjtu.edu.cn", "Owner", Role.STUDENT, null);
        User memberUser = createUser("member@sjtu.edu.cn", "Member", Role.STUDENT, "500002");
        createUser("admin@sjtu.edu.cn", "Admin", Role.ADMIN, null);
        String owner = login(ownerUser.getEmail());
        String member = login(memberUser.getEmail());
        String admin = login("admin@sjtu.edu.cn");

        long projectId = approvedProject(owner, admin);
        long membershipId = inviteAndAccept(owner, member, projectId, memberUser.getEmail());

        HttpResponse<String> duplicate = post(
            "/api/workspace/projects/" + projectId + "/member-invitations",
            owner,
            Map.of("email", memberUser.getEmail())
        );
        assertError(duplicate, 409, "MEMBERSHIP_ALREADY_EXISTS");

        long completed = activity(
            owner,
            projectId,
            LocalDate.now().plusDays(1),
            LocalDate.now().plusDays(2),
            "Completed"
        );
        long unfinished = activity(
            owner,
            projectId,
            LocalDate.now().plusDays(2),
            LocalDate.now().plusDays(5),
            "Unfinished"
        );
        assertThat(register(member, completed).statusCode()).isEqualTo(200);
        assertThat(register(member, unfinished).statusCode()).isEqualTo(200);
        var completedActivity = activities.findById(completed).orElseThrow();
        completedActivity.setStartDate(LocalDate.now().minusDays(5));
        completedActivity.setEndDate(LocalDate.now().minusDays(1));
        activities.saveAndFlush(completedActivity);

        HttpResponse<String> leave = post("/api/workspace/projects/" + projectId + "/leave", member, null);
        assertThat(body(leave).get("status").asText()).isEqualTo("leave_requested");
        assertThat(get("/api/workspace/projects/" + projectId, member).statusCode()).isEqualTo(200);

        JsonNode leaving = member(body(get("/api/workspace/projects/" + projectId, owner)), memberUser.getId());
        assertThat(leaving.get("membershipId").asLong()).isEqualTo(membershipId);
        assertThat(leaving.get("status").asText()).isEqualTo("leave_requested");

        HttpResponse<String> approved = post(
            "/api/workspace/projects/" + projectId + "/leave-requests/" + membershipId + "/decision",
            owner,
            Map.of("status", "approved")
        );
        assertThat(body(approved).get("status").asText()).isEqualTo("left");
        assertThat(get("/api/workspace/projects/" + projectId, member).statusCode()).isEqualTo(404);

        Map<Long, RegistrationStatus> statuses = registrations.findAll().stream()
            .collect(Collectors.toMap(Registration::getActivityId, Registration::getStatus));
        assertThat(statuses.get(completed)).isEqualTo(RegistrationStatus.PENDING);
        assertThat(statuses.get(unfinished)).isEqualTo(RegistrationStatus.CANCELLED);
    }

    @Test
    void ownerSeesAndWithdrawsPendingInvitations() throws Exception {
        User ownerUser = createUser("owner@sjtu.edu.cn", "Owner", Role.STUDENT, null);
        User invitedUser = createUser("invited@sjtu.edu.cn", "Invited", Role.STUDENT, "500010");
        createUser("admin@sjtu.edu.cn", "Admin", Role.ADMIN, null);
        String owner = login(ownerUser.getEmail());
        String invited = login(invitedUser.getEmail());
        String admin = login("admin@sjtu.edu.cn");
        long projectId = approvedProject(owner, admin);
        String path = "/api/workspace/projects/" + projectId + "/member-invitations";

        assertError(post(path, owner, Map.of("email", "someone@gmail.com")), 400, "INVALID_EMAIL_DOMAIN");
        long membershipId = body(post(path, owner, Map.of("email", invitedUser.getEmail()))).get("id").asLong();
        JsonNode pending = body(get(path, owner));
        assertThat(pending).hasSize(1);
        assertThat(pending.get(0).get("email").asText()).isEqualTo(invitedUser.getEmail());
        assertThat(get(path, invited).statusCode()).isEqualTo(404);
        assertThat(delete(path + "/" + membershipId, invited).statusCode()).isEqualTo(404);

        assertThat(delete(path + "/" + membershipId, owner).statusCode()).isEqualTo(200);
        assertThat(body(get(path, owner))).isEmpty();
        assertThat(body(get("/api/workspace/project-invitations", invited))).isEmpty();
        assertError(post("/api/workspace/project-invitations/" + membershipId + "/accept", invited, null),
            404, "MEMBERSHIP_NOT_FOUND");
        assertThat(delete(path + "/" + membershipId, owner).statusCode()).isEqualTo(404);
        assertThat(post(path, owner, Map.of("email", invitedUser.getEmail())).statusCode()).isEqualTo(200);
    }

    @Test
    void memberCanSubmitOutcomeButOnlyResubmitOwnRejectedOutcome() throws Exception {
        User ownerUser = createUser("owner@sjtu.edu.cn", "Owner", Role.STUDENT, null);
        User memberUser = createUser("member@sjtu.edu.cn", "Member", Role.STUDENT, null);
        createUser("admin@sjtu.edu.cn", "Admin", Role.ADMIN, null);
        String owner = login(ownerUser.getEmail());
        String member = login(memberUser.getEmail());
        String admin = login("admin@sjtu.edu.cn");
        long projectId = approvedProject(owner, admin);
        inviteAndAccept(owner, member, projectId, memberUser.getEmail());

        HttpResponse<String> memberOutcome = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            member,
            outcome("Member outcome")
        );
        assertThat(memberOutcome.statusCode()).isEqualTo(200);
        long memberOutcomeId = body(memberOutcome).get("id").asLong();

        HttpResponse<String> ownerOutcome = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcome("Owner outcome")
        );
        long ownerOutcomeId = body(ownerOutcome).get("id").asLong();
        // 待审成果对同队成员可见，项目外的人仍然拿不到文件。
        User outsiderUser = createUser("outsider@sjtu.edu.cn", "Outsider", Role.STUDENT, "500020");
        assertThat(get("/api/outcomes/" + ownerOutcomeId + "/resource", member).statusCode()).isEqualTo(200);
        assertThat(get("/api/outcomes/" + ownerOutcomeId + "/resource", login(outsiderUser.getEmail())).statusCode())
            .isEqualTo(404);

        assertThat(post(
            "/api/admin/outcomes/reviews/" + memberOutcomeId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "Revise")
        ).statusCode()).isEqualTo(200);
        assertThat(post(
            "/api/admin/outcomes/reviews/" + ownerOutcomeId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "Revise")
        ).statusCode()).isEqualTo(200);

        assertThat(postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes/" + memberOutcomeId + "/resubmit",
            member,
            outcome("Member outcome revised")
        ).statusCode()).isEqualTo(200);
        assertError(postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes/" + ownerOutcomeId + "/resubmit",
            member,
            outcome("Owner outcome tampered")
        ), 404, "OUTCOME_NOT_FOUND");
    }
    @Test
    void reachingCapacityClosesOtherPendingRequests() throws Exception {
        User ownerUser = createUser("owner@sjtu.edu.cn", "Owner", Role.STUDENT, null);
        User invitedUser = createUser("invited@sjtu.edu.cn", "Invited", Role.STUDENT, null);
        User applicantUser = createUser("applicant@sjtu.edu.cn", "Applicant", Role.STUDENT, null);
        createUser("admin@sjtu.edu.cn", "Admin", Role.ADMIN, null);
        String owner = login(ownerUser.getEmail());
        String applicant = login(applicantUser.getEmail());
        String admin = login("admin@sjtu.edu.cn");
        long projectId = approvedProject(owner, admin);

        assertThat(put(
            "/api/workspace/projects/" + projectId + "/member-limit",
            owner,
            Map.of("memberLimit", 1)
        ).statusCode()).isEqualTo(200);
        assertThat(body(get("/api/workspace/projects/" + projectId, owner)).get("memberLimit").asInt())
            .isEqualTo(1);

        HttpResponse<String> invitation = post(
            "/api/workspace/projects/" + projectId + "/member-invitations",
            owner,
            Map.of("email", invitedUser.getEmail())
        );
        assertThat(invitation.statusCode()).isEqualTo(200);
        long invitationId = body(invitation).get("id").asLong();

        put("/api/workspace/projects/" + projectId + "/recruitment", owner, Map.of("enabled", true));
        HttpResponse<String> application = post(
            "/api/locations/" + projectId + "/membership-applications",
            applicant,
            Map.of("note", "Last place")
        );
        long applicationId = body(application).get("id").asLong();

        assertThat(post(
            "/api/workspace/projects/" + projectId + "/membership-applications/" + applicationId + "/decision",
            owner,
            Map.of("status", "approved")
        ).statusCode()).isEqualTo(200);

        assertThat(memberships.findById(invitationId).orElseThrow().getStatus())
            .isEqualTo(ProjectMembershipStatus.CLOSED);
        assertThat(projects.findById(projectId).orElseThrow().isMemberRecruitmentEnabled()).isFalse();
        assertThat(memberships.countByProjectIdAndStatusIn(
            projectId,
            List.of(ProjectMembershipStatus.ACTIVE, ProjectMembershipStatus.LEAVE_REQUESTED)
        )).isEqualTo(1);
    }

    @Test
    void memberLimitCannotBeBelowActiveMembersAndIsOwnerOnly() throws Exception {
        User ownerUser = createUser("limit-owner@sjtu.edu.cn", "Owner", Role.STUDENT, null);
        User memberUser = createUser("limit-member@sjtu.edu.cn", "Member", Role.STUDENT, null);
        User otherUser = createUser("limit-other@sjtu.edu.cn", "Other", Role.STUDENT, null);
        User adminUser = createUser("limit-admin@sjtu.edu.cn", "Admin", Role.ADMIN, null);
        String owner = login(ownerUser.getEmail());
        String member = login(memberUser.getEmail());
        String other = login(otherUser.getEmail());
        String admin = login(adminUser.getEmail());
        long projectId = approvedProject(owner, admin);

        assertThat(put(
            "/api/workspace/projects/" + projectId + "/member-limit",
            member,
            Map.of("memberLimit", 2)
        ).statusCode()).isEqualTo(404);
        assertError(put(
            "/api/workspace/projects/" + projectId + "/member-limit",
            owner,
            Map.of("memberLimit", 0)
        ), 400, "VALIDATION_FAILED");

        inviteAndAccept(owner, member, projectId, memberUser.getEmail());
        inviteAndAccept(owner, other, projectId, otherUser.getEmail());
        assertError(put(
            "/api/workspace/projects/" + projectId + "/member-limit",
            owner,
            Map.of("memberLimit", 1)
        ), 409, "MEMBER_LIMIT_BELOW_ACTIVE");
    }

    private long approvedProject(String owner, String admin) throws Exception {
        HttpResponse<String> created = post("/api/workspace/projects/submit", owner, Map.of(
            "name", "Membership Test",
            "summary", "Membership integration test.",
            "locations", List.of(Map.of(
                "province", "Shanghai",
                "centroid", List.of(121.47, 31.23)
            )),
            "category", 0,
            "content", "Membership test content.",
            "outcomesPlan", List.of("Report"),
            "schedule", List.of(Map.of(
                "phase", "Survey",
                "date", LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).minusDays(3).toString(),
                "endDate", LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).plusDays(30).toString(),
                "locations", List.of(0)
            ))
        ));
        long projectId = body(created).get("id").asLong();
        assertThat(post(
            "/api/admin/projects/reviews/" + projectId + "/decision",
            admin,
            Map.of("decision", "approved")
        ).statusCode()).isEqualTo(200);
        return projectId;
    }

    private long inviteAndAccept(String owner, String member, long projectId, String email) throws Exception {
        HttpResponse<String> invited = post(
            "/api/workspace/projects/" + projectId + "/member-invitations",
            owner,
            Map.of("email", email)
        );
        long membershipId = body(invited).get("id").asLong();
        assertThat(post(
            "/api/workspace/project-invitations/" + membershipId + "/accept",
            member,
            null
        ).statusCode()).isEqualTo(200);
        return membershipId;
    }

    private long activity(String owner, long projectId, LocalDate start, LocalDate end, String title)
        throws Exception {
        HttpResponse<String> response = post(
            "/api/workspace/projects/" + projectId + "/activities",
            owner,
            Map.of(
                "title", title,
                "date", start.toString(),
                "endDate", end.toString(),
                "place", "Shanghai",
                "capacity", 0,
                "description", "Test",
                "locationSeqs", List.of(0)
            )
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return body(response).get("id").asLong();
    }

    private HttpResponse<String> register(String cookie, long activityId) throws Exception {
        return post("/api/activities/" + activityId + "/register", cookie, Map.of(
            "name", "Member",
            "studentId", "500002",
            "contact", "13800000000",
            "note", "Test"
        ));
    }

    private Map<String, Object> outcome(String title) {
        return Map.of(
            "title", title,
            "type", "image",
            "description", "Test outcome"
        );
    }
    private JsonNode member(JsonNode project, long userId) {
        for (JsonNode row : project.get("members")) {
            if (row.get("id").asLong() == userId) return row;
        }
        throw new AssertionError("Member not found: " + userId);
    }

    private User createUser(String email, String name, Role role, String studentId) {
        User user = basicUser(email, name, passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setStudentId(studentId);
        return users.save(user);
    }

    private User createUser(String email, String name, String hash) {
        return users.save(basicUser(email, name, hash));
    }

    private User basicUser(String email, String name, String hash) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(hash);
        user.setRole(Role.STUDENT);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        return user;
    }

    private String login(String email) throws Exception {
        HttpResponse<String> response = post(
            "/api/auth/login",
            null,
            Map.of("account", email, "password", PASSWORD)
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow().split(";", 2)[0];
    }

    private void assertError(HttpResponse<String> response, int status, String error) throws Exception {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(body(response).get("error").asText()).isEqualTo(error);
    }

    private void assertNotification(String cookie, String templateKey, String projectName) throws Exception {
        JsonNode notification = findNotification(cookie, templateKey);
        assertThat(notification).isNotNull();
        assertThat(notification.get("params").get("projectName").asText()).isEqualTo(projectName);
        assertThat(notification.get("resourceType").asText()).isEqualTo("project");
    }

    private void assertNoNotification(String cookie, String templateKey) throws Exception {
        assertThat(findNotification(cookie, templateKey)).isNull();
    }

    private JsonNode findNotification(String cookie, String templateKey) throws Exception {
        for (JsonNode notification : body(get("/api/account/notifications?limit=100", cookie)).get("items")) {
            if (templateKey.equals(notification.get("templateKey").asText())) return notification;
        }
        return null;
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path).header(HttpHeaders.CONTENT_TYPE, "application/json");
        builder = payload == null
            ? builder.POST(HttpRequest.BodyPublishers.noBody())
            : builder.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postOutcome(String path, String cookie, Object payload) throws Exception {
        MultipartTestBody.Body body = MultipartTestBody.outcome(
            json,
            payload,
            MultipartTestBody.image("outcome.png", payload.hashCode()),
            null
        );
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, body.contentType())
            .POST(body.publisher());
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String path, String cookie, Object payload) throws Exception {
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private JsonNode body(HttpResponse<String> response) throws Exception {
        return json.readTree(response.body());
    }
}
