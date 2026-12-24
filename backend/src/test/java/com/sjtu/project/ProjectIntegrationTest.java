package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

// 项目主链路：发布流转、封面上传、目录可见性与工作台统计。
class ProjectIntegrationTest extends ProjectTestSupport {

    private static final String COVER_PREFIX = "/uploads/project-covers/";

    @Test
    void submitApproveMakesProjectPublic() throws Exception {
        createUser("student@sjtu.edu.cn", "林知行", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());

        assertThat(bodyList(get("/api/locations", student))).isEmpty();

        HttpResponse<String> submitted = get("/api/workspace/projects/" + id, student);
        assertThat(submitted.statusCode()).isEqualTo(200);
        assertThat(json(submitted).get("reviewStatus").asText()).isEqualTo("pending");

        JsonNode reviews = json(get("/api/admin/projects/reviews", admin));
        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).get("status").asText()).isEqualTo("pending");
        assertThat(reviews.get(0).get("owner").asText()).isEqualTo("林知行");

        HttpResponse<String> decision = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "approved")
        );
        assertThat(decision.statusCode()).isEqualTo(200);
        assertThat(json(decision).get("status").asText()).isEqualTo("approved");

        JsonNode locations = json(get("/api/locations", student));
        assertThat(locations).hasSize(1);
        JsonNode loc = locations.get(0);
        assertThat(loc.get("name").asText()).isEqualTo("满满项目");
        assertThat(loc.get("summary").asText()).isNotBlank();
        assertThat(loc.get("locations")).hasSize(1);
        assertThat(loc.get("locations").get(0).get("centroid").get(0).asDouble()).isEqualTo(109.49);
        assertThat(loc.get("locations").get(0).get("centroid").get(1).asDouble()).isEqualTo(36.59);
        assertThat(loc.get("content").asText()).contains("## 宝塔山", "![宝塔山合影](/img/tower.svg)");

        // 审核通过即自动加入首页地图，无需管理员再手动保存地图配置。
        JsonNode homepage = json(get("/api/public/map/locations", null));
        assertThat(homepage).hasSize(1);
        assertThat(homepage.get(0).get("id").asText()).isEqualTo(String.valueOf(id));
    }

    // 正文按 Markdown 原文存取，含 HTML 字面量也不改写；转义由前端渲染层负责。
    @Test
    void projectContentAndHomepageTextRoundTripAsRawMarkdown() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        String markdown = "# 标题\n\n<script>alert(1)</script> 字面文本\n\n- 列表项";
        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("content", markdown);
        long id = createProject(student, payload);
        approveProject(student, admin, id);

        String published = json(get("/api/locations/" + id, student)).get("content").asText();
        assertThat(published).isEqualTo(markdown);

        HttpResponse<String> config = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of(
                "onHomepage", true,
                "display", Map.of("text", "**首页覆盖** 文案")
            )
        );
        assertThat(config.statusCode()).isEqualTo(200);

        String homepageText = json(get("/api/public/map/locations", null))
            .get(0).get("content").asText();
        assertThat(homepageText).isEqualTo("**首页覆盖** 文案");
    }

    @Test
    void overlongProjectNameReturnsValidationError() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("name", "x".repeat(121));

        HttpResponse<String> response = post("/api/workspace/projects/submit", student, payload);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void customCategoryIsPreservedInWorkspaceAndPublicViews() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("category", 9);
        payload.put("categoryName", "非遗技艺调研");

        long id = createProject(student, payload);
        JsonNode workspace = json(get("/api/workspace/projects/" + id, student));
        assertThat(workspace.get("category").asInt()).isEqualTo(9);
        assertThat(workspace.get("categoryName").asText()).isEqualTo("非遗技艺调研");

        approveProject(student, admin, id);
        JsonNode published = json(get("/api/locations/" + id, student));
        assertThat(published.get("categoryName").asText()).isEqualTo("非遗技艺调研");
    }

    @Test
    void overlongNestedDisplayTitleReturnsValidationError() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(student, projectPayload());
        approveProject(student, admin, id);

        HttpResponse<String> response = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of("onHomepage", true, "display", Map.of("title", "x".repeat(121)))
        );

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void projectCoverUploadReencodesAndReplacesImage() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        HttpResponse<String> created = writeProjectMultipart(
            "POST",
            "/api/workspace/projects/submit",
            student,
            projectPayload(),
            pngBytes(2048, 1280),
            "../../cover.png",
            "image/png"
        );
        assertThat(created.statusCode()).isEqualTo(200);
        JsonNode createdBody = json(created);
        long id = createdBody.get("id").asLong();
        String firstCover = createdBody.get("cover").asText();
        assertThat(firstCover).startsWith(COVER_PREFIX).endsWith(".jpg");
        assertThat(firstCover).doesNotContain("cover.png", "..", "\\");

        HttpResponse<byte[]> served = getBytes(firstCover, null);
        assertThat(served.statusCode()).isEqualTo(200);
        assertThat(served.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
            .contains("image/jpeg");
        assertThat(served.headers().firstValue("X-Content-Type-Options").orElse(""))
            .isEqualToIgnoringCase("nosniff");
        BufferedImage stored = ImageIO.read(new ByteArrayInputStream(served.body()));
        assertThat(stored).isNotNull();
        assertThat(stored.getWidth()).isLessThanOrEqualTo(1600);
        assertThat(stored.getHeight()).isLessThanOrEqualTo(1600);

        Map<String, Object> jsonUpdate = new java.util.LinkedHashMap<>(projectPayload());
        jsonUpdate.put("cover", "https://attacker.invalid/tracking.svg");
        var project = projects.findById(id).orElseThrow();
        project.setReviewStatus(com.sjtu.project.domain.ProjectReviewStatus.REJECTED);
        projects.saveAndFlush(project);
        HttpResponse<String> ignoredUrl = post("/api/workspace/projects/" + id + "/resubmit", student, jsonUpdate);
        assertThat(ignoredUrl.statusCode()).isEqualTo(200);
        assertThat(json(ignoredUrl).get("cover").asText()).isEqualTo(firstCover);

        project = projects.findById(id).orElseThrow();
        project.setReviewStatus(com.sjtu.project.domain.ProjectReviewStatus.REJECTED);
        projects.saveAndFlush(project);
        HttpResponse<String> replaced = writeProjectMultipart(
            "POST",
            "/api/workspace/projects/" + id + "/resubmit",
            student,
            projectPayload(),
            pngBytes(320, 200),
            "new.png",
            "image/png"
        );
        assertThat(replaced.statusCode()).isEqualTo(200);
        String secondCover = json(replaced).get("cover").asText();
        assertThat(secondCover).isNotEqualTo(firstCover);
        assertThat(Files.exists(coverFile(firstCover))).isFalse();
        assertThat(Files.exists(coverFile(secondCover))).isTrue();
    }

    @Test
    void projectCoverIsAvailableAsHomepageImageCandidate() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("content", "## 宝塔山\n\n走进革命旧址，聆听讲解。");

        HttpResponse<String> created = writeProjectMultipart(
            "POST",
            "/api/workspace/projects/submit",
            student,
            payload,
            pngBytes(320, 200),
            "cover.png",
            "image/png"
        );
        assertThat(created.statusCode()).isEqualTo(200);
        long id = json(created).get("id").asLong();
        String cover = json(created).get("cover").asText();
        approveProject(student, admin, id);

        JsonNode images = json(get("/api/admin/projects/published", admin)).get(0).get("images");
        assertThat(images).hasSize(1);
        assertThat(images.get(0).get("id").asText()).isEqualTo("cover");
        assertThat(images.get(0).get("label").asText()).isEqualTo("项目封面");
        assertThat(images.get(0).get("src").asText()).isEqualTo(cover);

        HttpResponse<String> config = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of("onHomepage", true, "display", Map.of("imageId", "cover"))
        );
        assertThat(config.statusCode()).isEqualTo(200);
        JsonNode publicMap = json(get("/api/public/map/locations", null));
        assertThat(publicMap.get(0).get("cover").asText()).isEqualTo(cover);
    }

    @Test
    void projectCoverRejectsForgedImageAndForeignOwner() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "其他学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");

        byte[] disguised = "not an image".getBytes(StandardCharsets.UTF_8);
        HttpResponse<String> invalid = writeProjectMultipart(
            "POST",
            "/api/workspace/projects/submit",
            student,
            projectPayload(),
            disguised,
            "cover.png",
            "image/png"
        );
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(json(invalid).get("error").asText()).isEqualTo("INVALID_PROJECT_COVER");
        assertThat(projects.count()).isZero();

        long id = createProject(student, projectPayload());
        HttpResponse<String> foreign = writeProjectMultipart(
            "POST",
            "/api/workspace/projects/" + id + "/resubmit",
            other,
            projectPayload(),
            pngBytes(32, 32),
            "cover.png",
            "image/png"
        );
        assertThat(foreign.statusCode()).isEqualTo(404);
        assertThat(json(foreign).get("error").asText()).isEqualTo("PROJECT_NOT_FOUND");
        assertThat(json(get("/api/workspace/projects/" + id, student)).get("cover").isNull()).isTrue();
    }

    @Test
    void homepageConfigCuratesMapAndOverridesDisplay() throws Exception {
        createUser("student@sjtu.edu.cn", "林知行", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        approveProject(student, admin, id);

        JsonNode published = json(get("/api/admin/projects/published", admin));
        assertThat(published).hasSize(1);
        JsonNode item = published.get(0);
        assertThat(item.get("id").asText()).isEqualTo(String.valueOf(id));
        assertThat(item.get("onHomepage").asBoolean()).isTrue();
        assertThat(item.get("images")).hasSize(1);
        assertThat(item.get("images").get(0).get("id").asText()).isEqualTo("img-1");

        HttpResponse<String> config = put(
            "/api/admin/projects/published/" + id + "/config",
            admin,
            Map.of(
                "onHomepage", true,
                "display", Map.of(
                    "title", "延安·红色研学",
                    "summary", "重走革命旧址",
                    "text", "",
                    "imageId", "img-1"
                )
            )
        );
        assertThat(config.statusCode()).isEqualTo(200);
        assertThat(json(config).get("onHomepage").asBoolean()).isTrue();

        JsonNode publicMap = json(get("/api/public/map/locations", null));
        assertThat(publicMap).hasSize(1);
        assertThat(publicMap.get(0).get("id").asText()).isEqualTo(String.valueOf(id));
        assertThat(publicMap.get(0).get("name").asText()).isEqualTo("延安·红色研学");
        assertThat(publicMap.get(0).get("summary").asText()).isEqualTo("重走革命旧址");
        assertThat(publicMap.get(0).get("cover").asText()).isEqualTo("/img/tower.svg");
    }

    @Test
    void managedListingTogglesLibraryVisibility() throws Exception {
        createUser("student@sjtu.edu.cn", "林知行", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        approveProject(student, admin, id);

        assertThat(get("/api/admin/projects", admin).statusCode()).isEqualTo(404);
        JsonNode managed = json(get("/api/admin/projects/managed", admin));
        assertThat(managed).hasSize(1);
        assertThat(managed.get(0).get("status").asText()).isEqualTo("online");
        assertThat(managed.get(0).get("owner").asText()).isEqualTo("林知行");

        assertThat(json(get("/api/locations", student))).hasSize(1);

        HttpResponse<String> offline = put(
            "/api/admin/projects/managed/" + id + "/status",
            admin,
            Map.of("status", "offline")
        );
        assertThat(offline.statusCode()).isEqualTo(200);
        assertThat(json(offline).get("status").asText()).isEqualTo("offline");

        assertThat(bodyList(get("/api/locations", student))).isEmpty();
        assertThat(bodyList(get("/api/public/map/locations", null))).isEmpty();
    }

    @Test
    void rejectRequiresNoteAndKeepsProjectUnpublished() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());

        HttpResponse<String> missingNote = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected")
        );
        assertThat(missingNote.statusCode()).isEqualTo(400);

        HttpResponse<String> rejected = post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "资料不足")
        );
        assertThat(rejected.statusCode()).isEqualTo(200);
        assertThat(json(rejected).get("status").asText()).isEqualTo("rejected");

        assertThat(bodyList(get("/api/locations", student))).isEmpty();
    }

    @Test
    void enforcesAuthenticationAndOwnership() throws Exception {
        createUser("student@sjtu.edu.cn", "学生一", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "学生二", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");

        assertThat(get("/api/locations", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/admin/projects/reviews", student).statusCode()).isEqualTo(403);

        long id = createProject(student, projectPayload());
        HttpResponse<String> foreignEdit = post("/api/workspace/projects/" + id + "/resubmit", other, projectPayload());
        assertThat(foreignEdit.statusCode()).isEqualTo(404);
    }

    @Test
    void emptyCatalogsAndHonest404ForLoggedInUsers() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        // 未登录仍然是 401。
        assertThat(get("/api/activities", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/results", null).statusCode()).isEqualTo(401);

        // 尚无活动/成果数据时，登录后拿到空列表而不是被误判为未登录。
        assertThat(bodyList(get("/api/activities", student))).isEmpty();
        assertThat(bodyList(get("/api/results", student))).isEmpty();

        HttpResponse<String> missingResult = get("/api/results/999", student);
        assertThat(missingResult.statusCode()).isEqualTo(404);
        assertThat(json(missingResult).get("error").asText()).isEqualTo("RESULT_NOT_FOUND");

        long id = createProject(student, projectPayload());
        approveProject(student, admin, id);
        assertThat(bodyList(get("/api/locations/" + id + "/activities", student))).isEmpty();
        assertThat(bodyList(get("/api/locations/" + id + "/results", student))).isEmpty();

        // 已登录访问不存在的路径必须是 404，不能被伪装成 401 触发前端强制跳登录。
        HttpResponse<String> unknown = get("/api/nonexistent", student);
        assertThat(unknown.statusCode()).isEqualTo(404);
        assertThat(json(unknown).get("error").asText()).isEqualTo("NOT_FOUND");
    }

    @Test
    void workspaceStatsCountsOwnProjects() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        createProject(student, projectPayload());
        createProject(student, projectPayload());

        JsonNode stats = json(get("/api/workspace/projects/stats", student));
        assertThat(stats.get("projectCount").asLong()).isEqualTo(2);
        assertThat(stats.get("ongoingCount").asLong()).isZero();
        assertThat(stats.get("pendingApplications").asLong()).isEqualTo(0);
        assertThat(stats.get("pendingMembershipApplications").asLong()).isEqualTo(0);
        assertThat(stats.get("pendingOutcomes").asLong()).isEqualTo(0);
    }

    private HttpResponse<String> writeProjectMultipart(
        String method,
        String path,
        String cookie,
        Object project,
        byte[] fileBytes,
        String filename,
        String contentType
    ) throws Exception {
        String boundary = "----project-cover-" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write((
            "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"project\"\r\n"
            + "Content-Type: application/json\r\n\r\n"
            + writeJson(project) + "\r\n"
            + "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"cover\"; filename=\"" + filename + "\"\r\n"
            + "Content-Type: " + contentType + "\r\n\r\n"
        ).getBytes(StandardCharsets.UTF_8));
        body.write(fileBytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder builder = request(path)
            .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
            .method(method, HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<byte[]> getBytes(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).GET();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private byte[] pngBytes(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private Path coverFile(String coverUrl) {
        return uploadDir.resolve("project-covers").resolve(coverUrl.substring(COVER_PREFIX.length()));
    }

    private List<JsonNode> bodyList(HttpResponse<String> response) throws Exception {
        JsonNode node = json(response);
        return objectMapper.convertValue(node, new com.fasterxml.jackson.core.type.TypeReference<List<JsonNode>>() {});
    }
}
