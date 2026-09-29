package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class ScheduleCompletionIntegrationTest extends ProjectTestSupport {
    @Test
    void ownerCanCompleteAndUndoWithPersistentScheduleAndAccessChecks() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("other@sjtu.edu.cn", "其他学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String other = loginCookie("other@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(owner, projectPayload());
        String detail = "/api/workspace/projects/" + id;
        String endpoint = detail + "/schedule/0";
        assertThat(patch(endpoint, owner, Map.of("done", true)).statusCode()).isEqualTo(409);
        approveProject(owner, admin, id);
        JsonNode original = json(get(detail, owner)).get("schedule").get(0);
        assertThat(patch(endpoint, other, Map.of("done", true)).statusCode()).isEqualTo(404);
        assertThat(patch(endpoint, owner, Map.of()).statusCode()).isEqualTo(400);
        assertThat(patch(detail + "/schedule/-1", owner, Map.of("done", true)).statusCode()).isEqualTo(404);
        assertThat(patch(detail + "/schedule/1", owner, Map.of("done", true)).statusCode()).isEqualTo(404);
        HttpResponse<String> completed = patch(endpoint, owner, Map.of("done", true));
        assertThat(completed.statusCode()).isEqualTo(200);
        assertThat(json(completed).get("schedule").get(0).get("done").asBoolean()).isTrue();
        JsonNode saved = json(get(detail, owner)).get("schedule").get(0);
        assertThat(saved.get("done").asBoolean()).isTrue();
        for (String field : new String[] {"phase", "date", "endDate", "locations"}) {
            assertThat(saved.get(field)).isEqualTo(original.get(field));
        }
        assertThat(patch(endpoint, owner, Map.of("done", true)).statusCode()).isEqualTo(200);
        assertThat(patch(endpoint, owner, Map.of("done", false)).statusCode()).isEqualTo(200);
        assertThat(json(get(detail, owner)).get("schedule").get(0).get("done").asBoolean()).isFalse();
    }

    private HttpResponse<String> patch(String path, String cookie, Object payload) throws Exception {
        return client.send(request(path)
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .header(HttpHeaders.COOKIE, cookie)
            .method("PATCH", HttpRequest.BodyPublishers.ofString(writeJson(payload)))
            .build(), HttpResponse.BodyHandlers.ofString());
    }
}
