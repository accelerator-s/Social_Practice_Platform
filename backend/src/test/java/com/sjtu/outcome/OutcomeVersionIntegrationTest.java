package com.sjtu.outcome;

import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.user.domain.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OutcomeVersionIntegrationTest extends OutcomeTestSupport {
    @Test
    void historyLinksDecisionsAndRestorationIsAnotherSubmission() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        createUser("reader@sjtu.edu.cn", "读者", Role.STUDENT);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        String reader = loginCookie("reader@sjtu.edu.cn");
        long project = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, project);
        String base = "/api/workspace/projects/" + project + "/outcomes";
        long id = submitOutcome(owner, project, outcomePayload("初稿"));
        String versions = "/api/outcomes/" + id + "/versions";
        String decide = "/api/admin/outcomes/reviews/" + id + "/decision";
        String restore = base + "/" + id + "/versions/1/restore?expected=2";
        assertThat(post(decide, admin, Map.of("decision", "rejected", "note", "补充说明")).statusCode()).isEqualTo(200);
        assertThat(postOutcome(base + "/" + id + "/resubmit", owner, Map.of("title", "手记",
            "type", "text", "content", "修订内容"), null, null).statusCode()).isEqualTo(200);
        assertThat(post(decide + "?expected=1", admin, Map.of("decision", "approved")).statusCode()).isEqualTo(409);
        var history = json(get(versions, owner));
        assertThat(history).hasSize(2);
        assertThat(history.get(0).get("status").asText()).isEqualTo("pending");
        assertThat(history.get(1).get("reviewNote").asText()).isEqualTo("补充说明");
        assertThat(history.get(1).get("reviewId")).isEqualTo(json(get("/api/admin/reviews/records", admin)).get(0).get("id"));
        assertThat(post(restore, owner, null).statusCode()).isEqualTo(409);
        assertThat(post(decide, admin, Map.of("decision", "rejected", "note", "请换回图片")).statusCode()).isEqualTo(200);
        assertThat(postOutcome(base + "/" + id + "/resubmit?expected=1", owner,
            outcomePayload("旧页面"), null, null).statusCode()).isEqualTo(409);
        assertThat(post(restore, reader, null).statusCode()).isEqualTo(404);
        var result = json(post(restore, owner, null));
        assertThat(result.get("status").asText()).isEqualTo("pending");
        assertThat(result.get("revision").asInt()).isEqualTo(3);
        assertThat(result.get("title").asText()).isEqualTo("初稿");
        assertThat(post(restore, owner, null).statusCode()).isEqualTo(409);
        assertThat(json(get("/api/results/search", reader)).get("total").asInt()).isZero();
        approveOutcome(admin, id);
        var reviewed = json(get(versions, admin));
        assertThat(reviewed).hasSize(3);
        assertThat(reviewed.get(0).get("restoredFrom").asInt()).isEqualTo(1);
        assertThat(reviewed.get(0).get("status").asText()).isEqualTo("approved");
        assertThat(json(get(versions + "/2", owner)).get("content").asText()).isEqualTo("修订内容");
        assertThat(get(versions, reader).statusCode()).isEqualTo(404);
        assertThat(get(versions + "/2", reader).statusCode()).isEqualTo(404);
        assertThat(get(versions + "/1/resource", reader).statusCode()).isEqualTo(404);
        assertThat(get(versions + "/1/resource", admin).statusCode()).isEqualTo(200);
        assertThat(get(result.get("url").asText(), reader).statusCode()).isEqualTo(200);
    }

    @Test
    void pagedSearchFiltersBeforeCountingAndLimitsBodySize() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long project = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, project);
        String base = "/api/workspace/projects/" + project + "/outcomes";
        for (int n = 1; n <= 3; n++) {
            var row = json(postOutcome(base, owner, Map.of("title", "Trip " + n, "type", "text",
                "content", "a".repeat(500)), null, null));
            if (n < 3) approveOutcome(admin, row.get("id").asLong());
        }
        String path = "/api/results/search?q=trip&size=1&projectId=" + project;
        var first = json(get(path, owner));
        assertThat(first.get("total").asInt()).isEqualTo(2);
        assertThat(first.get("items")).hasSize(1);
        assertThat(first.at("/items/0/title").asText()).isEqualTo("Trip 2");
        assertThat(first.at("/items/0/content").asText()).hasSize(200);
        assertThat(json(get(path + "&page=2", owner)).at("/items/0/title").asText()).isEqualTo("Trip 1");
        assertThat(json(get(path + "&sort=oldest", owner)).at("/items/0/title").asText()).isEqualTo("Trip 1");
        assertThat(json(get(path + "&type=image", owner)).get("total").asInt()).isZero();
        assertThat(get(path + "&page=0", owner).statusCode()).isEqualTo(400);
        assertThat(put("/api/admin/projects/managed/" + project + "/status", admin, Map.of("status", "offline")).statusCode()).isEqualTo(200);
        assertThat(json(get(path, owner)).get("total").asInt()).isZero();
    }
}
