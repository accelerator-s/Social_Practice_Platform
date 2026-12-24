package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;

// 项目送审与审核结果通知：管理员收到待审核提醒，负责人收到通过或驳回结果。
class ProjectNotificationIntegrationTest extends ProjectTestSupport {

    @Test
    void projectSubmissionAndReviewDecisionNotifyReviewersAndOwner() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        JsonNode pending = findNotification(admin, "project.review.pending");
        assertThat(pending).isNotNull();
        assertThat(pending.get("resourceType").asText()).isEqualTo("project");
        assertThat(pending.get("resourceId").asText()).isEqualTo(String.valueOf(id));
        assertThat(pending.get("params").get("projectName").asText()).isEqualTo("满满项目");
        assertThat(findNotification(student, "project.review.pending")).isNull();

        assertThat(post("/api/admin/projects/reviews/" + id + "/decision", admin,
            Map.of("decision", "rejected", "note", "补充材料")).statusCode()).isEqualTo(200);
        JsonNode rejected = findNotification(student, "project.review.rejected");
        assertThat(rejected).isNotNull();
        assertThat(rejected.get("params").get("note").asText()).isEqualTo("补充材料");
        assertThat(findNotification(admin, "project.review.rejected")).isNull();

        assertThat(post("/api/workspace/projects/" + id + "/resubmit", student, projectPayload())
            .statusCode()).isEqualTo(200);
        assertThat(countNotifications(admin, "project.review.pending")).isEqualTo(2);

        assertThat(post("/api/admin/projects/reviews/" + id + "/decision", admin,
            Map.of("decision", "approved")).statusCode()).isEqualTo(200);
        JsonNode approved = findNotification(student, "project.review.approved");
        assertThat(approved).isNotNull();
        assertThat(approved.get("params").get("projectName").asText()).isEqualTo("满满项目");
        assertThat(findNotification(admin, "project.review.approved")).isNull();
    }

    private JsonNode findNotification(String cookie, String templateKey) throws Exception {
        for (JsonNode item : json(get("/api/account/notifications?limit=100", cookie)).get("items")) {
            if (templateKey.equals(item.get("templateKey").asText())) return item;
        }
        return null;
    }

    private int countNotifications(String cookie, String templateKey) throws Exception {
        int count = 0;
        for (JsonNode item : json(get("/api/account/notifications?limit=100", cookie)).get("items")) {
            if (templateKey.equals(item.get("templateKey").asText())) count++;
        }
        return count;
    }
}
