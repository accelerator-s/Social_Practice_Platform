package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

// 管理员为项目地点配置展示图：挑项目图 / 上传新图 / 清除。
class AdminLocationImageIntegrationTest extends ProjectTestSupport {

    @Test
    void pickImageFromProjectPoolRoundTrip() throws Exception {
        long id = approvedProject();
        String admin = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> picked = put(
            "/api/admin/projects/published/" + id + "/locations/0/image",
            admin,
            Map.of("imageId", "img-1")
        );
        assertThat(picked.statusCode()).isEqualTo(200);
        assertThat(json(picked).get("locations").get(0).get("image").asText())
            .isEqualTo("/img/tower.svg");

        // 列表接口回显同一份地点图，admin 前端刷新后仍可见。
        JsonNode listed = json(get("/api/admin/projects/published", admin));
        assertThat(listed.get(0).get("locations").get(0).get("image").asText())
            .isEqualTo("/img/tower.svg");
    }

    @Test
    void uploadStoresReencodedJpeg() throws Exception {
        long id = approvedProject();
        String admin = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> uploaded = uploadImage(id, 0, admin, pngBytes(), "spot.png", "image/png");
        assertThat(uploaded.statusCode()).isEqualTo(200);
        String image = json(uploaded).get("locations").get(0).get("image").asText();
        assertThat(image).startsWith("/uploads/location-images/" + id + "-0-").endsWith(".jpg");

        Path stored = uploadDir.resolve("location-images")
            .resolve(image.substring("/uploads/location-images/".length()));
        assertThat(Files.exists(stored)).isTrue();
    }

    @Test
    void clearRemovesImageAndUploadedFile() throws Exception {
        long id = approvedProject();
        String admin = loginCookie("admin@sjtu.edu.cn");
        uploadImage(id, 0, admin, pngBytes(), "spot.png", "image/png");

        HttpResponse<String> cleared = delete(
            "/api/admin/projects/published/" + id + "/locations/0/image", admin);
        assertThat(cleared.statusCode()).isEqualTo(200);
        assertThat(json(cleared).get("locations").get(0).get("image").isNull()).isTrue();

        // 清除时上传文件一并删掉，不留孤儿。
        Path dir = uploadDir.resolve("location-images");
        try (Stream<Path> files = Files.list(dir)) {
            assertThat(files.filter(f -> f.getFileName().toString().startsWith(id + "-0-"))).isEmpty();
        }
    }

    @Test
    void rejectsNonAdminAndInvalidTargets() throws Exception {
        long id = approvedProject();
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> forbidden = put(
            "/api/admin/projects/published/" + id + "/locations/0/image",
            student,
            Map.of("imageId", "img-1")
        );
        assertThat(forbidden.statusCode()).isEqualTo(403);

        HttpResponse<String> badSeq = put(
            "/api/admin/projects/published/" + id + "/locations/5/image",
            admin,
            Map.of("imageId", "img-1")
        );
        assertThat(badSeq.statusCode()).isEqualTo(404);
        assertThat(json(badSeq).get("error").asText()).isEqualTo("LOCATION_NOT_FOUND");

        HttpResponse<String> badImage = put(
            "/api/admin/projects/published/" + id + "/locations/0/image",
            admin,
            Map.of("imageId", "img-99")
        );
        assertThat(badImage.statusCode()).isEqualTo(400);
        assertThat(json(badImage).get("error").asText()).isEqualTo("IMAGE_NOT_FOUND");
    }

    @Test
    void uploadRejectsNonImagePayload() throws Exception {
        long id = approvedProject();
        String admin = loginCookie("admin@sjtu.edu.cn");

        HttpResponse<String> rejected = uploadImage(
            id, 0, admin, "not an image".getBytes(StandardCharsets.UTF_8), "fake.png", "image/png");
        assertThat(rejected.statusCode()).isEqualTo(400);
        assertThat(json(rejected).get("error").asText()).isEqualTo("INVALID_LOCATION_IMAGE");
    }

    private long approvedProject() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "管理员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(student, projectPayload());
        submitAndApprove(student, admin, id);
        return id;
    }

    private HttpResponse<String> uploadImage(
        long projectId,
        int seq,
        String cookie,
        byte[] fileBytes,
        String filename,
        String contentType
    ) throws Exception {
        String boundary = "----location-image-" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write((
            "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"image\"; filename=\"" + filename + "\"\r\n"
            + "Content-Type: " + contentType + "\r\n\r\n"
        ).getBytes(StandardCharsets.UTF_8));
        body.write(fileBytes);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder builder = request(
                "/api/admin/projects/published/" + projectId + "/locations/" + seq + "/image")
            .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
            .PUT(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        if (cookie != null) builder.header(HttpHeaders.COOKIE, cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private byte[] pngBytes() throws Exception {
        BufferedImage image = new BufferedImage(8, 6, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0x2F6B4F);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
