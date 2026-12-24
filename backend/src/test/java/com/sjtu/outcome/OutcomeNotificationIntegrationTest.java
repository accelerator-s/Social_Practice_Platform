package com.sjtu.outcome;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import org.junit.jupiter.api.Test;

// 成果提交待审时提醒有审核权限的管理员。
class OutcomeNotificationIntegrationTest extends OutcomeTestSupport {

    @Test
    void submissionNotifiesOutcomeReviewers() throws Exception {
        createUser("owner@sjtu.edu.cn", "负责人", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String owner = loginCookie("owner@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long projectId = createProject(owner, projectPayload());
        submitAndApprove(owner, admin, projectId);

        long outcomeId = submitOutcome(owner, projectId, outcomePayload("待审成果"));
        JsonNode pending = findNotification(admin, "outcome.review.pending");
        assertThat(pending).isNotNull();
        assertThat(pending.get("resourceType").asText()).isEqualTo("outcome");
        assertThat(pending.get("resourceId").asText()).isEqualTo(String.valueOf(outcomeId));
        assertThat(pending.get("params").get("projectName").asText()).isEqualTo("满满项目");
        assertThat(pending.get("params").get("outcomeTitle").asText()).isEqualTo("待审成果");
        assertThat(findNotification(owner, "outcome.review.pending")).isNull();
    }

    private JsonNode findNotification(String cookie, String templateKey) throws Exception {
        for (JsonNode item : json(get("/api/account/notifications?limit=100", cookie)).get("items")) {
            if (templateKey.equals(item.get("templateKey").asText())) return item;
        }
        return null;
    }
}
