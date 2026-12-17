package com.sjtu.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.sjtu.user.domain.Role;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// 申报材料链路：快照回显、多地点录入、送审完整性校验与审核详情。
class ProjectDeclarationIntegrationTest extends ProjectTestSupport {

    @Test
    void fullDeclarationSnapshotRoundTrip() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("locations", List.of(Map.of(
            "province", "陕西省",
            "adcode", 610000,
            "city", "延安市",
            "cityAdcode", 610600,
            "address", "宝塔区嘉岭路",
            "centroid", List.of(109.49, 36.59)
        )));
        payload.put("school", "交通大学");
        long id = createProject(student, payload);

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("name").asText()).isEqualTo("满满项目");
        assertThat(detail.get("summary").asText()).isNotBlank();
        JsonNode location = detail.get("locations").get(0);
        assertThat(location.get("province").asText()).isEqualTo("陕西省");
        assertThat(location.get("adcode").asInt()).isEqualTo(610000);
        assertThat(location.get("city").asText()).isEqualTo("延安市");
        assertThat(location.get("cityAdcode").asInt()).isEqualTo(610600);
        assertThat(location.get("address").asText()).isEqualTo("宝塔区嘉岭路");
        assertThat(location.get("centroid").get(0).asDouble()).isEqualTo(109.49);
        assertThat(detail.get("school").asText()).isEqualTo("交通大学");
        assertThat(detail.get("cover").isNull()).isTrue();
        assertThat(detail.get("content").asText()).contains("## 宝塔山");
        assertThat(detail.get("outcomesPlan")).hasSize(1);
        assertThat(detail.get("schedule")).hasSize(1);
        assertThat(detail.get("reviewStatus").asText()).isEqualTo("pending");
    }

    // 多地点按提交顺序回显；更新为整表替换，不残留旧地点。
    @Test
    void multipleLocationsRoundTripAndReplaceOnUpdate() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("locations", List.of(
            Map.of("province", "陕西省", "city", "延安市", "centroid", List.of(109.49, 36.59)),
            Map.of("province", "上海市", "city", "上海市", "centroid", List.of(121.47, 31.23))
        ));
        long id = createProject(student, payload);

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("locations")).hasSize(2);
        assertThat(detail.get("locations").get(0).get("city").asText()).isEqualTo("延安市");
        assertThat(detail.get("locations").get(1).get("city").asText()).isEqualTo("上海市");

        payload.put("locations", List.of(
            Map.of("province", "云南省", "city", "昆明市", "centroid", List.of(102.71, 25.05))
        ));
        var rejected = projects.findById(id).orElseThrow();
        rejected.setReviewStatus(com.sjtu.project.domain.ProjectReviewStatus.REJECTED);
        projects.saveAndFlush(rejected);
        HttpResponse<String> updated = post("/api/workspace/projects/" + id + "/resubmit", student, payload);
        assertThat(updated.statusCode()).isEqualTo(200);
        JsonNode after = json(updated);
        assertThat(after.get("locations")).hasSize(1);
        assertThat(after.get("locations").get(0).get("city").asText()).isEqualTo("昆明市");
    }

    // centroid 元素为 null 的地点按非法项过滤，不得触发 500。
    @Test
    void nullCentroidElementsAreFilteredSilently() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        java.util.List<Object> centroid = new java.util.ArrayList<>();
        centroid.add(null);
        centroid.add(null);
        payload.put("locations", List.of(
            Map.of("province", "陕西省", "centroid", centroid),
            Map.of("province", "上海市", "centroid", List.of(121.47, 31.23))
        ));
        long id = createProject(student, payload);

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("locations")).hasSize(1);
        assertThat(detail.get("locations").get(0).get("province").asText()).isEqualTo("上海市");
    }

    // 提交必须至少包含一个有效地点。
    @Test
    void submitRejectsMissingLocations() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("locations", List.of());
        HttpResponse<String> submitted = post("/api/workspace/projects/submit", student, payload);
        assertThat(submitted.statusCode()).isEqualTo(400);
        assertThat(json(submitted).get("error").asText()).isEqualTo("PROJECT_INCOMPLETE");
    }

    // 行程每行必须绑定已申报地点，下标越界同样拒绝。
    @Test
    void submitRejectsScheduleWithoutLocationBinding() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");

        Map<String, Object> unbound = new java.util.LinkedHashMap<>(projectPayload());
        unbound.put("schedule", List.of(Map.of("phase", "前期调研", "date", "2026-08-01")));
        HttpResponse<String> unboundSubmit =
            post("/api/workspace/projects/submit", student, unbound);
        assertThat(unboundSubmit.statusCode()).isEqualTo(400);
        assertThat(json(unboundSubmit).get("error").asText()).isEqualTo("PROJECT_INCOMPLETE");

        Map<String, Object> outOfRange = new java.util.LinkedHashMap<>(projectPayload());
        outOfRange.put("schedule", List.of(Map.of(
            "phase", "前期调研",
            "date", "2026-08-01",
            "endDate", "2026-08-01",
            "locations", List.of(3)
        )));
        HttpResponse<String> outOfRangeSubmit =
            post("/api/workspace/projects/submit", student, outOfRange);
        assertThat(outOfRangeSubmit.statusCode()).isEqualTo(400);
        assertThat(json(outOfRangeSubmit).get("error").asText()).isEqualTo("PROJECT_INCOMPLETE");
    }

    @Test
    void submitRejectsIncompleteMaterials() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        Map<String, Object> payload = Map.of("name", "只有名字");

        HttpResponse<String> submitted = post("/api/workspace/projects/submit", student, payload);

        assertThat(submitted.statusCode()).isEqualTo(400);
        assertThat(json(submitted).get("error").asText()).isEqualTo("PROJECT_INCOMPLETE");
        assertThat(json(submitted).get("message").asText()).isEqualTo("申报材料不完整");
    }

    @Test
    void everyScheduleRowMustHaveValidDatesAndIntegerLocationIndexes() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        Map<String, Object> valid = Map.of("phase", "调研", "date", "2026-08-01",
            "endDate", "2026-08-02", "locations", List.of(0));
        for (Map<String, Object> invalid : List.<Map<String, Object>>of(
            Map.of("phase", "", "date", "2026-08-01", "endDate", "2026-08-02", "locations", List.of(0)),
            Map.of("phase", "调研", "date", "2026-08-02", "endDate", "2026-08-01", "locations", List.of(0)),
            Map.of("phase", "调研", "date", "2026-02-30", "endDate", "2026-03-01", "locations", List.of(0)),
            Map.of("phase", "调研", "date", "2026-08-01", "endDate", "2026-08-02", "locations", List.of(0.5))
        )) {
            Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
            payload.put("schedule", List.of(valid, invalid));
            assertThat(post("/api/workspace/projects/submit", student, payload).statusCode()).isEqualTo(400);
        }
    }

    @Test
    void ongoingCountExcludesUnapprovedProjects() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        long id = createProject(student, projectPayload());
        assertThat(json(get("/api/workspace/projects/stats", student)).get("ongoingCount").asInt()).isZero();
        post("/api/admin/projects/reviews/" + id + "/decision", admin,
            Map.of("decision", "rejected", "note", "补充材料"));
        assertThat(json(get("/api/workspace/projects/stats", student)).get("ongoingCount").asInt()).isZero();
        assertThat(post("/api/workspace/projects/" + id + "/resubmit", student, projectPayload()).statusCode()).isEqualTo(200);
        approveProject(student, admin, id);
        assertThat(json(get("/api/workspace/projects/stats", student)).get("ongoingCount").asInt()).isEqualTo(1);
    }

    @Test
    void accountProjectCountUsesOwnedProjects() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        String student = loginCookie("student@sjtu.edu.cn");
        createProject(student, projectPayload());
        assertThat(json(get("/api/account/stats", student)).get("activeProjects").asInt()).isEqualTo(1);
    }

    @Test
    void rejectedProjectExposesReviewNoteInWorkspace() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        long id = createProject(student, projectPayload());
        post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "资料不足")
        );

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("reviewStatus").asText()).isEqualTo("rejected");
        assertThat(detail.get("reviewNote").asText()).isEqualTo("资料不足");
    }

    @Test
    void reviewDetailCarriesDeclarationMaterials() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");

        Map<String, Object> payload = new java.util.LinkedHashMap<>(projectPayload());
        payload.put("locations", List.of(Map.of(
            "province", "陕西省",
            "city", "延安市",
            "centroid", List.of(109.49, 36.59)
        )));
        payload.put("school", "交通大学");
        long id = createProject(student, payload);

        JsonNode detail = json(get("/api/admin/projects/reviews/" + id, admin));
        assertThat(detail.get("locations").get(0).get("city").asText()).isEqualTo("延安市");
        assertThat(detail.get("school").asText()).isEqualTo("交通大学");
        assertThat(detail.get("cover").isNull()).isTrue();
        assertThat(detail.get("content").asText()).contains("## 宝塔山");
        assertThat(detail.get("outcomesPlan")).hasSize(1);
        assertThat(detail.get("schedule")).hasSize(1);
        assertThat(detail.has("members")).isFalse();
    }

    // 重报校验失败时事务整体回滚，名称、简介、地点和审核状态都应保持修改前的值。
    @Test
    void failedResubmitKeepsPreviousDeclaration() throws Exception {
        createUser("student@sjtu.edu.cn", "学生", Role.STUDENT);
        createUser("admin@sjtu.edu.cn", "审核员", Role.ADMIN);
        String student = loginCookie("student@sjtu.edu.cn");
        String admin = loginCookie("admin@sjtu.edu.cn");
        Map<String, Object> original = new java.util.LinkedHashMap<>(projectPayload());
        long id = createProject(student, original);
        assertThat(post(
            "/api/admin/projects/reviews/" + id + "/decision",
            admin,
            Map.of("decision", "rejected", "note", "补充材料")
        ).statusCode()).isEqualTo(200);

        Map<String, Object> invalid = new java.util.LinkedHashMap<>(original);
        invalid.put("name", "修改后的项目");
        invalid.put("summary", "修改后的简介");
        invalid.put("content", "   ");
        invalid.put("locations", List.of(Map.of(
            "province", "上海市",
            "city", "上海市",
            "centroid", List.of(121.47, 31.23)
        )));
        HttpResponse<String> failed = post(
            "/api/workspace/projects/" + id + "/resubmit", student, invalid);
        assertThat(failed.statusCode()).isEqualTo(400);
        assertThat(json(failed).get("error").asText()).isEqualTo("PROJECT_INCOMPLETE");

        JsonNode detail = json(get("/api/workspace/projects/" + id, student));
        assertThat(detail.get("reviewStatus").asText()).isEqualTo("rejected");
        assertThat(detail.get("reviewNote").asText()).isEqualTo("补充材料");
        assertThat(detail.get("name").asText()).isEqualTo("满满项目");
        assertThat(detail.get("summary").asText()).isEqualTo("走进革命圣地开展红色教育实践。");
        assertThat(detail.get("content").asText()).contains("## 宝塔山");
        assertThat(detail.get("locations")).hasSize(1);
        assertThat(detail.get("locations").get(0).get("province").asText()).isEqualTo("陕西省");
    }
}
