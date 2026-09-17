package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.superadmin.repository.AuditLogRepository;
import com.sjtu.superadmin.service.UploadAnomalyRecorder;
import com.sjtu.user.domain.Role;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

class ProjectContentImageIntegrationTest extends ProjectTestSupport {
    @Autowired AuditLogRepository auditLogs;

    @Test
    void submissionUploadsAndReencodesContentImage() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        var response = submitImage("/api/workspace/projects/submit", student, pngBytes(), "../../photo.png");
        assertThat(response.statusCode()).isEqualTo(200);
        var project = json(response);
        assertThat(project.get("reviewStatus").asText()).isEqualTo("pending");
        String content = project.get("content").asText();
        assertThat(content).doesNotContain("/__declaration_image_").contains("/uploads/project-content/");
        String url = content.substring(content.indexOf('(') + 1, content.indexOf(')'));
        var imageResponse = client.send(request(url).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
        assertThat(imageResponse.statusCode()).isEqualTo(200);
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageResponse.body()));
        assertThat(image.getWidth()).isLessThanOrEqualTo(1600);
        assertThat(imageResponse.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
    }

    @Test
    void submittedImageIsAvailableForHomepageSelection() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        var response = submitImage("/api/workspace/projects/submit", student, pngBytes(), "photo.png");
        long id = json(response).get("id").asLong();
        approveProject(student, admin, id);
        var images = json(get("/api/admin/projects/published", admin)).get(0).get("images");
        assertThat(images).hasSize(1);
        assertThat(images.get(0).get("src").asText()).startsWith("/uploads/project-content/");
    }

    @Test
    void invalidImageRollsBackSubmissionAndIsAudited() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        long count = projects.count();
        var response = submitImage("/api/workspace/projects/submit", student, "<?php ?>".getBytes(StandardCharsets.UTF_8), "a.png");
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("error").asText()).isEqualTo("INVALID_CONTENT_IMAGE");
        assertThat(projects.count()).isEqualTo(count);
        assertThat(auditLogs.findAll()).anySatisfy(log -> {
            assertThat(log.getAction()).isEqualTo(UploadAnomalyRecorder.ACTION);
            assertThat(log.getTargetId()).isEqualTo("project-submission");
            assertThat(log.getDetail()).isEqualTo("INVALID_CONTENT_IMAGE");
        });
    }

    @Test
    void foreignOwnerAndAnonymousCannotSubmitChanges() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "其他学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        long id = createProject(student, projectPayload());
        var project = projects.findById(id).orElseThrow();
        project.setReviewStatus(ProjectReviewStatus.REJECTED);
        projects.saveAndFlush(project);
        assertThat(submitImage("/api/workspace/projects/" + id + "/resubmit", other, pngBytes(), "a.png").statusCode()).isEqualTo(404);
        assertThat(submitImage("/api/workspace/projects/submit", null, pngBytes(), "a.png").statusCode()).isEqualTo(401);
    }

    @Test
    void incompleteSubmissionDoesNotCreateProjectAndOldWritesAreUnavailable() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        assertThat(post("/api/workspace/projects/submit", student, Map.of("name", "未填完")).statusCode()).isEqualTo(400);
        assertThat(projects.count()).isZero();
        assertThat(post("/api/workspace/projects", student, projectPayload()).statusCode()).isIn(404, 405);
        long id = createProject(student, projectPayload());
        assertThat(put("/api/workspace/projects/" + id, student, projectPayload()).statusCode()).isIn(404, 405);
        assertThat(post("/api/workspace/projects/" + id + "/submit", student, null).statusCode()).isIn(404, 405);
        assertThat(post("/api/workspace/projects/" + id + "/resubmit", student, projectPayload()).statusCode()).isEqualTo(409);
    }

    private HttpResponse<String> submitImage(String path, String cookie, byte[] bytes, String filename) throws Exception {
        var payload = new LinkedHashMap<>(projectPayload());
        payload.put("content", "![现场照片](/__declaration_image_0__)");
        String boundary = "----submission-" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"project\"\r\n"
            + "Content-Type: application/json\r\n\r\n" + writeJson(payload) + "\r\n--" + boundary
            + "\r\nContent-Disposition: form-data; name=\"images\"; filename=\"" + filename
            + "\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(bytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        var builder = request(path).header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private byte[] pngBytes() throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2048, 1280, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }
}
