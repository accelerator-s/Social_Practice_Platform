package com.sjtu.outcome;

import static com.sjtu.support.MultipartTestBody.image;
import static org.assertj.core.api.Assertions.assertThat;

import com.sjtu.user.domain.Role;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OutcomeStatsIntegrationTest extends OutcomeTestSupport {
    @Test
    void digestIsScopedToProjectAndVersionReuseDoesNotInflateStats() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        createUser("reader@sjtu.edu.cn", "读者", Role.STUDENT);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        String reader = loginCookie("reader@sjtu.edu.cn");
        long project = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, project);
        String path = "/api/workspace/projects/" + project + "/outcomes";
        assertThat(get(path + "/stats", reader).statusCode()).isEqualTo(404);
        assertThat(json(get(path + "/stats", owner)).get("total").asInt()).isZero();
        var payload = outcomePayload("图像");
        long before = fileCount();
        var bad = postBatch(path + "/batch", owner, payload, List.of(image("a.png", 23), image("b.png", 23)));
        assertThat(bad.statusCode()).isEqualTo(409);
        assertThat(json(bad).get("message").asText()).contains("第 2 个文件");
        assertThat(fileCount()).isEqualTo(before);
        var first = json(postOutcome(path, owner, payload, image("a.png", 23), null));
        long id = first.get("id").asLong();
        var duplicate = postOutcome(path, owner, payload, image("renamed.png", 23), null);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(json(duplicate).get("error").asText()).isEqualTo("DUPLICATE_OUTCOME_FILE");
        assertThat(post("/api/admin/outcomes/reviews/" + id + "/decision", admin,
            Map.of("decision", "rejected", "note", "补充说明")).statusCode()).isEqualTo(200);
        assertThat(postOutcome(path + "/" + id + "/resubmit", owner, outcomePayload("修订图像"),
            image("renamed.png", 23), null).statusCode()).isEqualTo(200);
        assertThat(fileCount()).isEqualTo(before + 1);
        approveOutcome(admin, id);
        assertThat(postOutcome(path, owner, payload, image("a.png", 24), null).statusCode()).isEqualTo(200);
        var stats = json(get(path + "/stats", owner));
        assertThat(stats.get("total").asInt()).isEqualTo(2);
        assertThat(stats.get("approved").asInt()).isEqualTo(1);
        assertThat(stats.get("pending").asInt()).isEqualTo(1);
        assertThat(stats.at("/types/image").asInt()).isEqualTo(2);
        assertThat(stats.at("/authors/0/count").asInt()).isEqualTo(2);
        assertThat(stats.get("fileBytes").asLong()).isPositive();
        assertThat(stats.get("trend")).hasSize(30);
        int submissions = 0;
        for (var n : stats.get("trend")) submissions += n.asInt();
        assertThat(submissions).isEqualTo(3);
        long other = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, other);
        assertThat(postOutcome("/api/workspace/projects/" + other + "/outcomes", owner,
            payload, image("a.png", 23), null).statusCode()).isEqualTo(200);
    }
}
