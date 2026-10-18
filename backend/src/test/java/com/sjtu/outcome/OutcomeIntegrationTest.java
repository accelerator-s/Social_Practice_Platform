package com.sjtu.outcome;

import static org.assertj.core.api.Assertions.assertThat;
import static com.sjtu.support.MultipartTestBody.image;
import static com.sjtu.support.MultipartTestBody.mp4;
import static com.sjtu.support.MultipartTestBody.pdf;
import static com.sjtu.support.MultipartTestBody.textAsImage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.activity.repository.ActivityRepository;
import com.sjtu.activity.repository.RegistrationRepository;
import com.sjtu.auth.repository.AuthSessionRepository;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.repository.ProjectMembershipRepository;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.MultipartTestBody;
import com.sjtu.support.MultipartTestBody.FilePart;
import com.sjtu.user.domain.Role;
import com.sjtu.user.domain.User;
import com.sjtu.user.domain.UserStatus;
import com.sjtu.user.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
class OutcomeIntegrationTest {

    private static final String PASSWORD = "123456";

    @TempDir
    static Path privateUploadDir;

    @DynamicPropertySource
    static void uploadProperties(DynamicPropertyRegistry registry) {
        registry.add("app.upload.private-dir", () -> privateUploadDir.toString());
    }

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

    @Autowired
    com.sjtu.support.security.SecurityRateLimitRepository rateLimits;

    @BeforeEach
    void cleanDatabase() {
        rateLimits.deleteAll();
        registrations.deleteAll();
        activities.deleteAll();
        outcomes.deleteAll();
        memberships.deleteAll();
        projects.deleteAll();
        sessions.deleteAll();
        users.deleteAll();
    }

    @Test
    void submitReviewApproveMakesOutcomePublic() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        HttpResponse<String> submitted = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcomePayload("实践纪录片"),
            image("record.png"),
            image("record-cover.png")
        );
        assertThat(submitted.statusCode()).isEqualTo(200);
        JsonNode outcome = json(submitted);
        assertThat(outcome.get("status").asText()).isEqualTo("pending");
        long outcomeId = outcome.get("id").asLong();

        // 待审时不出现在公开成果库。
        assertThat(bodyList(get("/api/results", owner))).isEmpty();

        JsonNode reviews = json(get("/api/admin/outcomes/reviews", admin));
        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).get("status").asText()).isEqualTo("pending");
        assertThat(reviews.get(0).get("project").asText()).isEqualTo("满满项目");
        assertThat(reviews.get(0).get("submittedBy").asText()).isEqualTo("负责人");

        JsonNode detail = json(get("/api/admin/outcomes/reviews/" + outcomeId, admin));
        assertThat(detail.get("sourceUrl").asText())
            .isEqualTo("/api/outcomes/" + outcomeId + "/resource");
        assertThat(detail.get("originalFileName").asText()).isEqualTo("record.png");
        assertThat(get("/api/outcomes/" + outcomeId + "/resource", owner).statusCode()).isEqualTo(200);
        assertThat(get("/api/outcomes/" + outcomeId + "/resource", admin).statusCode()).isEqualTo(200);

        HttpResponse<String> approved = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(approved.statusCode()).isEqualTo(200);
        assertThat(json(approved).get("status").asText()).isEqualTo("approved");

        // 通过后进入成果库、详情与项目成果页。
        JsonNode results = json(get("/api/results", owner));
        assertThat(results).hasSize(1);
        assertThat(results.get(0).get("id").asText()).isEqualTo(String.valueOf(outcomeId));
        assertThat(results.get(0).get("projectId").asText()).isEqualTo(String.valueOf(projectId));
        assertThat(results.get(0).get("thumbnail").asText())
            .isEqualTo("/api/outcomes/" + outcomeId + "/cover");
        assertThat(results.get(0).get("url").asText())
            .isEqualTo("/api/outcomes/" + outcomeId + "/resource");
        assertThat(results.get(0).get("date").asText()).isNotBlank();

        assertThat(get("/api/results/" + outcomeId, owner).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/locations/" + projectId + "/results", owner))).hasSize(1);

        // 工作台侧状态与统计同步。
        JsonNode mine = json(get("/api/workspace/projects/" + projectId, owner));
        assertThat(mine.get("outcomes")).hasSize(1);
        assertThat(mine.get("outcomes").get(0).get("status").asText()).isEqualTo("approved");
        assertThat(json(get("/api/workspace/projects/stats", owner)).get("pendingOutcomes").asLong()).isEqualTo(0);
    }

    @Test
    void rejectionRequiresNoteAndAllowsResubmit() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        long outcomeId = submitOutcome(owner, projectId, outcomePayload("待驳成果"));

        // 待审成果不可重新提交。
        HttpResponse<String> resubmitPending = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes/" + outcomeId + "/resubmit",
            owner,
            outcomePayload("待驳成果"),
            null,
            null
        );
        assertThat(resubmitPending.statusCode()).isEqualTo(409);
        assertThat(json(resubmitPending).get("error").asText()).isEqualTo("OUTCOME_NOT_RESUBMITTABLE");

        // 驳回必须填写意见。
        HttpResponse<String> missingNote = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "rejected")
        );
        assertThat(missingNote.statusCode()).isEqualTo(400);
        assertThat(json(missingNote).get("error").asText()).isEqualTo("REVIEW_NOTE_REQUIRED");

        HttpResponse<String> rejected = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "  素材不清晰  ")
        );
        assertThat(rejected.statusCode()).isEqualTo(200);
        assertThat(json(rejected).get("status").asText()).isEqualTo("rejected");
        assertThat(json(rejected).get("reviewNote").asText()).isEqualTo("素材不清晰");

        // 被驳回后可重新提交，回到待审并清掉旧审核记录。
        Map<String, Object> edited = outcomePayload("修改后的成果");
        edited.put("description", "补充清晰素材后的说明。");
        String resourceUrl = json(get("/api/workspace/projects/" + projectId, owner))
            .get("outcomes").get(0).get("url").asText();
        HttpResponse<String> resubmitted = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes/" + outcomeId + "/resubmit",
            owner,
            edited,
            null,
            null
        );
        assertThat(resubmitted.statusCode()).isEqualTo(200);
        assertThat(json(resubmitted).get("status").asText()).isEqualTo("pending");
        assertThat(json(resubmitted).get("title").asText()).isEqualTo("修改后的成果");
        assertThat(json(resubmitted).get("url").asText()).isEqualTo(resourceUrl);
        assertThat(json(resubmitted).get("originalFileName").asText()).isEqualTo("record.png");
        assertThat(json(resubmitted).get("description").asText()).isEqualTo("补充清晰素材后的说明。");
        assertThat(json(resubmitted).get("reviewNote").isNull()).isTrue();

        JsonNode detail = json(get("/api/admin/outcomes/reviews/" + outcomeId, admin));
        assertThat(detail.get("status").asText()).isEqualTo("pending");

        // 重复裁决拦截。
        assertThat(post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        ).statusCode()).isEqualTo(200);
        HttpResponse<String> decidedTwice = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decidedTwice.statusCode()).isEqualTo(409);
        assertThat(json(decidedTwice).get("error").asText()).isEqualTo("OUTCOME_NOT_PENDING");
    }

    @Test
    void offlineProjectHidesApprovedOutcomes() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        long outcomeId = submitOutcome(owner, projectId, outcomePayload("下线测试"));
        approveOutcome(admin, outcomeId);

        assertThat(json(get("/api/results", owner))).hasSize(1);

        assertThat(put(
            "/api/admin/projects/managed/" + projectId + "/status",
            admin,
            Map.of("status", "offline")
        ).statusCode()).isEqualTo(200);

        assertThat(bodyList(get("/api/results", owner))).isEmpty();
        HttpResponse<String> hidden = get("/api/results/" + outcomeId, owner);
        assertThat(hidden.statusCode()).isEqualTo(404);
        assertThat(json(hidden).get("error").asText()).isEqualTo("RESULT_NOT_FOUND");
        assertThat(get("/api/locations/" + projectId + "/results", owner).statusCode()).isEqualTo(404);
    }

    @Test
    void draftProjectRejectsOutcomeSubmission() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        String owner = loginCookie("owner@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());

        HttpResponse<String> response = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcomePayload("草稿期成果"),
            image("draft.png"),
            null
        );
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json(response).get("error").asText()).isEqualTo("PROJECT_NOT_APPROVED");
    }

    @Test
    void approvedOutcomeDrivesHasResultsFlag() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        assertThat(json(get("/api/locations/" + projectId, owner)).get("hasResults").asBoolean()).isFalse();

        long outcomeId = submitOutcome(owner, projectId, outcomePayload("事实成果"));
        // 待审阶段不点亮标志，审核通过后才认定"有成果"。
        assertThat(json(get("/api/locations/" + projectId, owner)).get("hasResults").asBoolean()).isFalse();
        approveOutcome(admin, outcomeId);
        assertThat(json(get("/api/locations/" + projectId, owner)).get("hasResults").asBoolean()).isTrue();
    }

    @Test
    void permissionAndValidationBoundaries() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "外人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        // 学生角色访问审核端点被拒。
        assertThat(get("/api/admin/outcomes/reviews", owner).statusCode()).isEqualTo(403);
        assertThat(get("/api/admin/reviews/records", owner).statusCode()).isEqualTo(403);

        // 他人项目提交按 404 处理。
        assertThat(postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            other,
            outcomePayload("x"),
            image("other.png"),
            null
        )
            .statusCode()).isEqualTo(404);

        // 新成果必须有原文件，且后端按真实文件内容校验格式。
        HttpResponse<String> missingFile = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcomePayload("缺少文件"),
            null,
            null
        );
        assertThat(missingFile.statusCode()).isEqualTo(400);
        assertThat(json(missingFile).get("error").asText()).isEqualTo("OUTCOME_RESOURCE_REQUIRED");

        HttpResponse<String> fakeImage = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcomePayload("伪装图片"),
            textAsImage("fake.png"),
            null
        );
        assertThat(fakeImage.statusCode()).isEqualTo(400);
        assertThat(json(fakeImage).get("error").asText()).isEqualTo("INVALID_OUTCOME_FILE");

        Map<String, Object> badType = outcomePayload("非法类型");
        badType.put("type", "podcast");
        HttpResponse<String> badTypeResp = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            badType,
            image("bad-type.png"),
            null
        );
        assertThat(badTypeResp.statusCode()).isEqualTo(400);
        assertThat(json(badTypeResp).get("error").asText()).isEqualTo("INVALID_OUTCOME_TYPE");

        // 无效裁决与不存在的成果。
        long outcomeId = submitOutcome(owner, projectId, outcomePayload("正常成果"));
        assertThat(get("/api/outcomes/" + outcomeId + "/resource", other).statusCode()).isEqualTo(404);
        HttpResponse<String> badDecision = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "maybe")
        );
        assertThat(badDecision.statusCode()).isEqualTo(400);
        assertThat(json(badDecision).get("error").asText()).isEqualTo("INVALID_DECISION");
        assertThat(get("/api/admin/outcomes/reviews/999999", admin).statusCode()).isEqualTo(404);
    }

    @Test
    void articleAndVideoFilesUseControlledContentTypes() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        Map<String, Object> article = outcomePayload("实践报告");
        article.put("type", "article");
        long articleId = json(postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            article,
            pdf("report.pdf"),
            null
        )).get("id").asLong();
        HttpResponse<String> pdfResponse = get("/api/outcomes/" + articleId + "/resource", owner);
        assertThat(pdfResponse.statusCode()).isEqualTo(200);
        assertThat(pdfResponse.headers().firstValue("Content-Type").orElse(""))
            .startsWith("application/pdf");
        assertThat(pdfResponse.headers().firstValue("Content-Disposition").orElse(""))
            .startsWith("attachment");

        Map<String, Object> video = outcomePayload("实践视频");
        video.put("type", "video");
        long videoId = json(postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            video,
            mp4("practice.mp4"),
            null
        )).get("id").asLong();
        HttpResponse<String> videoResponse = get("/api/outcomes/" + videoId + "/resource", owner);
        assertThat(videoResponse.statusCode()).isEqualTo(200);
        assertThat(videoResponse.headers().firstValue("Content-Type").orElse(""))
            .startsWith("video/mp4");
        assertThat(videoResponse.headers().firstValue("X-Content-Type-Options").orElse(""))
            .isEqualTo("nosniff");
        assertThat(getWithHeader(
            "/api/outcomes/" + videoId + "/resource",
            owner,
            "Range",
            "bytes=0-7"
        ).statusCode()).isEqualTo(206);
    }

    @Test
    void replacingAndRollingBackUploadsCleansPrivateFiles() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        long outcomeId = submitOutcome(owner, projectId, outcomePayload("待替换成果"));
        String previousKey = outcomes.findById(outcomeId).orElseThrow().getResourceStorageKey();
        assertThat(Files.isRegularFile(privateUploadDir.resolve("outcomes").resolve(previousKey))).isTrue();
        assertThat(post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "请替换原图")
        ).statusCode()).isEqualTo(200);

        HttpResponse<String> replaced = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes/" + outcomeId + "/resubmit",
            owner,
            outcomePayload("已替换成果"),
            image("replacement.png"),
            null
        );
        assertThat(replaced.statusCode()).isEqualTo(200);
        String currentKey = outcomes.findById(outcomeId).orElseThrow().getResourceStorageKey();
        assertThat(currentKey).isNotEqualTo(previousKey);
        assertThat(Files.exists(privateUploadDir.resolve("outcomes").resolve(previousKey))).isFalse();
        assertThat(Files.isRegularFile(privateUploadDir.resolve("outcomes").resolve(currentKey))).isTrue();

        long before = fileCount();
        HttpResponse<String> rolledBack = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            owner,
            outcomePayload("回滚成果"),
            image("will-rollback.png"),
            textAsImage("fake-cover.png")
        );
        assertThat(rolledBack.statusCode()).isEqualTo(400);
        assertThat(fileCount()).isEqualTo(before);
    }

    @Test
    void reviewNoteAcceptsFiveHundredCharactersAndRejectsLongerInput() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        long acceptedId = submitOutcome(owner, projectId, outcomePayload("五百字审核意见"));
        HttpResponse<String> accepted = post(
            "/api/admin/outcomes/reviews/" + acceptedId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "评".repeat(500))
        );
        assertThat(accepted.statusCode()).isEqualTo(200);
        assertThat(json(accepted).get("reviewNote").asText()).hasSize(500);

        long rejectedId = submitOutcome(owner, projectId, outcomePayload("超长审核意见"));
        HttpResponse<String> rejected = post(
            "/api/admin/outcomes/reviews/" + rejectedId + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "评".repeat(501))
        );
        assertThat(rejected.statusCode()).isEqualTo(400);
        assertThat(outcomes.findById(rejectedId).orElseThrow().getReviewStatus().apiValue())
            .isEqualTo("pending");
    }

    @Test
    void reviewRecordsAndStatsMergeProjectsAndOutcomes() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        long approvedOutcome = submitOutcome(owner, projectId, outcomePayload("通过成果"));
        approveOutcome(admin, approvedOutcome);
        long rejectedOutcome = submitOutcome(owner, projectId, outcomePayload("驳回成果"));
        assertThat(post(
            "/api/admin/outcomes/reviews/" + rejectedOutcome + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "内容不符")
        ).statusCode()).isEqualTo(200);
        long pendingOutcome = submitOutcome(owner, projectId, outcomePayload("待审成果"));
        assertThat(pendingOutcome).isPositive();

        // 已审记录 = 1 项目 + 2 成果，待审的不计入。
        JsonNode records = json(get("/api/admin/reviews/records", admin));
        assertThat(records).hasSize(3);
        List<String> ids = bodyList(get("/api/admin/reviews/records", admin)).stream()
            .map(n -> n.get("id").asText())
            .toList();
        assertThat(ids).contains("p-" + projectId, "o-" + approvedOutcome, "o-" + rejectedOutcome);
        for (JsonNode record : records) {
            assertThat(record.get("reviewer").asText()).isEqualTo("审核员");
            assertThat(record.get("at").asText()).isNotBlank();
        }

        JsonNode stats = json(get("/api/admin/projects/review-stats", admin));
        assertThat(stats.get("pendingProjects").asLong()).isEqualTo(0);
        assertThat(stats.get("pendingOutcomes").asLong()).isEqualTo(1);
        assertThat(stats.get("reviewedTotal").asLong()).isEqualTo(3);

        assertThat(json(get("/api/workspace/projects/stats", owner)).get("pendingOutcomes").asLong()).isEqualTo(1);
    }

    @Test
    void categoriesAndRichContentStayScopedAndModerated() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "外人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        String base = "/api/workspace/projects/" + projectId;
        var created = post(base + "/outcome-categories", owner, Map.of("name", "调研报告", "description", "报告及研究发现"));
        assertThat(created.statusCode()).isEqualTo(200);
        long categoryId = json(created).get("id").asLong();
        assertThat(post(base + "/outcome-categories", other, Map.of("name", "越权")).statusCode()).isEqualTo(404);
        assertThat(get(base + "/outcome-categories", other).statusCode()).isEqualTo(404);
        assertThat(post(base + "/outcome-categories", owner, Map.of("name", "调研报告")).statusCode()).isEqualTo(409);
        var submitted = postOutcome(base + "/outcomes", owner,
            Map.of("title", "调研纪实", "type", "text", "content", "## 发现\n\n**正文** <script>alert(1)</script>", "categoryId", categoryId), null, null);
        assertThat(submitted.statusCode()).isEqualTo(200);
        assertThat(json(submitted).get("category").get("description").asText()).isEqualTo("报告及研究发现");
        assertThat(json(submitted).get("url").isNull()).isTrue();
        assertThat(json(get("/api/results", other))).isEmpty();
        long id = json(submitted).get("id").asLong();
        approveOutcome(admin, id);
        assertThat(json(get("/api/results/" + id, other)).get("content").asText()).contains("**正文**");
        assertThat(put(base + "/outcome-categories/" + categoryId, owner,
            Map.of("name", "实践报告", "description", "分类说明")).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/results/" + id, other)).get("category").get("name").asText()).isEqualTo("实践报告");
        assertThat(put(base + "/outcome-categories/assign/" + id, other, Map.of("categoryId", categoryId)).statusCode()).isEqualTo(404);
        assertThat(put(base + "/outcome-categories/assign/" + id, owner, Map.of()).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/results/" + id, owner)).get("category").isNull()).isTrue();
        assertThat(put(base + "/outcome-categories/assign/" + id, owner, Map.of("categoryId", categoryId)).statusCode()).isEqualTo(200);
        var deleted = client.send(request(base + "/outcome-categories/" + categoryId)
            .header(HttpHeaders.COOKIE, owner).DELETE().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(deleted.statusCode()).isEqualTo(200);
        assertThat(json(get("/api/results/" + id, owner)).get("category").isNull()).isTrue();
    }

    @Test
    void linksAndCrossProjectCategoriesAreValidated() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn"), admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        long second = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        submitAndApprove(owner, admin, second);
        String base = "/api/workspace/projects/" + projectId;
        long category = json(post("/api/workspace/projects/" + second + "/outcome-categories", owner, Map.of("name", "其他项目"))).get("id").asLong();
        assertThat(postOutcome(base + "/outcomes", owner, Map.of("title", "错配", "type", "text", "content", "正文", "categoryId", category), null, null).statusCode()).isEqualTo(400);
        for (String url : List.of("javascript:alert(1)", "data:text/html,test", "//example.com", "https://user:pass@example.com", "https://example.com\\@evil.com")) {
            assertThat(postOutcome(base + "/outcomes", owner, Map.of("title", "新闻", "type", "link", "url", url), null, null).statusCode()).isEqualTo(400);
        }
        var news = postOutcome(base + "/outcomes", owner, Map.of("title", "新闻报道", "type", "link", "url", "https://news.example.com/report"), null, null);
        assertThat(news.statusCode()).isEqualTo(200);
        long id = json(news).get("id").asLong();
        assertThat(json(news).get("url").asText()).isEqualTo("https://news.example.com/report");
        assertThat(get("/api/outcomes/" + id + "/resource", owner).statusCode()).isEqualTo(404);
        assertThat(postOutcome(base + "/outcomes", owner, Map.of("title", "空正文", "type", "text", "content", "  "), null, null).statusCode()).isEqualTo(400);
    }

    @Test
    void batchRollsBackDatabaseAndFilesOnAnyFailure() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn"), admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        String path = "/api/workspace/projects/" + projectId + "/outcomes/batch";
        long before = fileCount();
        var bad = postBatch(path, owner, outcomePayload("批量"), List.of(image("first.png"), textAsImage("bad.png")));
        assertThat(bad.statusCode()).isEqualTo(400);
        assertThat(outcomes.count()).isZero();
        assertThat(fileCount()).isEqualTo(before);
        var good = postBatch(path, owner, outcomePayload("批量"), List.of(image("first.png"), image("second.png")));
        assertThat(good.statusCode()).isEqualTo(200);
        assertThat(json(good)).hasSize(2);
        assertThat(json(good).get(0).get("title").asText()).isEqualTo("first.png");
        assertThat(outcomes.count()).isEqualTo(2);
        assertThat(postBatch(path, owner, outcomePayload("过量"), java.util.Collections.nCopies(21, image("many.png"))).statusCode()).isEqualTo(400);
        assertThat(outcomes.count()).isEqualTo(2);
    }

    @Test
    void documentsRejectSpoofedAndActiveFilesAndExposeSafePreview() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn"), admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);
        String base = "/api/workspace/projects/" + projectId + "/outcomes";
        var metadata = Map.of("title", "调研文档", "type", "article");
        try (var input = getClass().getResourceAsStream("/outcome/simple.doc")) {
            byte[] bytes = input.readAllBytes();
            var legacyWord = postOutcome(base, owner, metadata, new FilePart("report.doc", "application/msword", bytes), null);
            assertThat(legacyWord.statusCode()).isEqualTo(200);
            assertThat(json(legacyWord).get("documentText").asText()).isNotBlank();
            try (var fs = new org.apache.poi.poifs.filesystem.POIFSFileSystem(new java.io.ByteArrayInputStream(bytes));
                 var activeOutput = new java.io.ByteArrayOutputStream()) {
                var pool = (org.apache.poi.poifs.filesystem.DirectoryEntry) fs.getRoot().getEntry("ObjectPool");
                pool.createDocument("embedded", new java.io.ByteArrayInputStream(new byte[]{1, 2, 3}));
                fs.writeFilesystem(activeOutput);
                assertThat(postOutcome(base, owner, metadata, new FilePart("embedded.doc", "application/msword", activeOutput.toByteArray()), null).statusCode()).isEqualTo(400);
            }
        }
        var output = new java.io.ByteArrayOutputStream();
        try (var doc = new org.apache.poi.xwpf.usermodel.XWPFDocument()) {
            doc.createParagraph().createRun().setText("正文 <img src=x onerror=alert(1)>");
            doc.write(output);
        }
        var word = postOutcome(base, owner, metadata, new FilePart("report.docx", "application/octet-stream", output.toByteArray()), null);
        assertThat(word.statusCode()).isEqualTo(200);
        assertThat(json(word).get("documentText").asText()).contains("正文 <img");
        String wordUrl = json(word).get("url").asText();
        assertThat(get(wordUrl, owner).headers().firstValue("Content-Disposition").orElse("")).startsWith("attachment");
        assertThat(postOutcome(base, owner, metadata, image("fake.docx"), null).statusCode()).isEqualTo(400);
        assertThat(postOutcome(base, owner, metadata, new FilePart("fake.pdf", "application/pdf", "%PDF-1.7 fake".getBytes()), null).statusCode()).isEqualTo(400);
        var pdfResult = postOutcome(base, owner, metadata, pdf("report.pdf"), null);
        assertThat(pdfResult.statusCode()).isEqualTo(200);
        var preview = get(json(pdfResult).get("url").asText(), owner);
        assertThat(preview.headers().firstValue("Content-Disposition").orElse("")).startsWith("attachment");
        assertThat(preview.headers().firstValue("Content-Security-Policy").orElse("")).contains("sandbox");
        output.reset();
        try (var doc = new org.apache.pdfbox.pdmodel.PDDocument()) {
            doc.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            doc.getDocumentCatalog().setOpenAction(new org.apache.pdfbox.pdmodel.interactive.action.PDActionJavaScript("app.alert('bad')"));
            doc.save(output);
        }
        assertThat(postOutcome(base, owner, metadata, new FilePart("active.pdf", "application/pdf", output.toByteArray()), null).statusCode()).isEqualTo(400);
        output.reset();
        try (var zip = new java.util.zip.ZipOutputStream(output)) {
            zip.putNextEntry(new java.util.zip.ZipEntry("word/vbaProject.bin")); zip.write(new byte[]{1}); zip.closeEntry();
        }
        assertThat(postOutcome(base, owner, metadata, new FilePart("macros.docx", "application/zip", output.toByteArray()), null).statusCode()).isEqualTo(400);
    }

    private HttpResponse<String> postBatch(String path, String cookie, Object payload, List<FilePart> resources) throws Exception {
        var body = MultipartTestBody.outcomeBatch(objectMapper, payload, resources);
        return client.send(request(path).header(HttpHeaders.CONTENT_TYPE, body.contentType())
            .header(HttpHeaders.COOKIE, cookie).POST(body.publisher()).build(), HttpResponse.BodyHandlers.ofString());
    }

    private Map<String, Object> outcomePayload(String title) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        payload.put("type", "image");
        payload.put("description", "实践过程影像记录。");
        return payload;
    }

    private long submitOutcome(String cookie, long projectId, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = postOutcome(
            "/api/workspace/projects/" + projectId + "/outcomes",
            cookie,
            payload,
            image("record.png"),
            null
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private void approveOutcome(String admin, long outcomeId) throws Exception {
        HttpResponse<String> decision = post(
            "/api/admin/outcomes/reviews/" + outcomeId + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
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
                "date", "2026-08-01",
                "endDate", "2026-08-01",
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

    private long createProject(String cookie, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = post("/api/workspace/projects/submit", cookie, payload);
        assertThat(response.statusCode()).isEqualTo(200);
        return json(response).get("id").asLong();
    }

    private void createUser(String email, String name, Role role) {
        User user = new User();
        user.setName(name);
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

    private HttpResponse<String> getWithHeader(
        String path,
        String cookie,
        String name,
        String value
    ) throws Exception {
        HttpRequest.Builder builder = request(path).header(name, value).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long fileCount() throws Exception {
        Path directory = privateUploadDir.resolve("outcomes");
        if (!Files.isDirectory(directory)) return 0;
        try (var paths = Files.list(directory)) {
            return paths.filter(Files::isRegularFile).count();
        }
    }

    private HttpResponse<String> postOutcome(
        String path,
        String cookie,
        Object payload,
        FilePart resource,
        FilePart cover
    ) throws Exception {
        MultipartTestBody.Body body = MultipartTestBody.outcome(objectMapper, payload, resource, cover);
        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, body.contentType())
            .POST(body.publisher());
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
