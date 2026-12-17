package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReviewHistoryIntegrationTest extends ProjectTestSupport {
    @Test
    void reviewHistorySurvivesResubmissionAndKeepsSnapshots() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(student, projectPayload());
        String decisionPath = "/api/admin/projects/reviews/" + id + "/decision";

        assertThat(post(decisionPath, student, Map.of("decision", "approved")).statusCode()).isEqualTo(403);
        assertThat(post(decisionPath, admin, Map.of("decision", "rejected", "note", "  ")).statusCode()).isEqualTo(400);
        assertThat(json(get("/api/admin/reviews/records", admin))).isEmpty();
        assertThat(post(decisionPath, admin, Map.of("decision", "rejected", "note", "补充行程")).statusCode()).isEqualTo(200);
        JsonNode first = json(get("/api/admin/reviews/records", admin)).get(0);
        assertThat(first.get("note").asText()).isEqualTo("补充行程");

        Map<String, Object> revised = new LinkedHashMap<>(projectPayload());
        revised.put("name", "补充材料后的项目");
        assertThat(post("/api/workspace/projects/" + id + "/resubmit", student, revised).statusCode()).isEqualTo(200);
        assertThat(json(get("/api/admin/reviews/records", admin))).hasSize(1);
        assertThat(json(get("/api/admin/projects/review-stats", admin)).get("reviewedTotal").asLong()).isEqualTo(1);

        assertThat(post(decisionPath, admin, Map.of("decision", "approved")).statusCode()).isEqualTo(200);
        assertThat(post(decisionPath, admin, Map.of("decision", "approved")).statusCode()).isEqualTo(409);
        JsonNode records = json(get("/api/admin/reviews/records", admin));
        assertThat(records).hasSize(2);
        assertThat(records.get(1)).isEqualTo(first);
        assertThat(records.get(0).get("target").asText()).isEqualTo("补充材料后的项目");
        assertThat(records.get(1).get("target").asText()).isEqualTo("满满项目");
        assertThat(records.get(0).get("id")).isNotEqualTo(first.get("id"));
        assertThat(json(get("/api/admin/projects/review-stats", admin)).get("reviewedTotal").asLong()).isEqualTo(2);
        assertThat(get("/api/admin/reviews/records", student).statusCode()).isEqualTo(403);
    }
}
