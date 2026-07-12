package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.Outcome;
import com.sjtu.outcome.domain.OutcomeReviewStatus;
import com.sjtu.outcome.dto.ResultResponse;
import com.sjtu.outcome.repository.OutcomeRepository;
import com.sjtu.project.domain.Project;
import com.sjtu.project.domain.ProjectListingStatus;
import com.sjtu.project.domain.ProjectReviewStatus;
import com.sjtu.project.repository.ProjectRepository;
import com.sjtu.support.exception.BusinessException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 公开成果库：只暴露已过审成果，且所属项目须已发布（APPROVED 且 ONLINE）。
@Service
public class ResultCatalogService {

    private final OutcomeRepository outcomes;
    private final ProjectRepository projects;

    public ResultCatalogService(OutcomeRepository outcomes, ProjectRepository projects) {
        this.outcomes = outcomes;
        this.projects = projects;
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> listAll() {
        List<Long> projectIds = publishedProjectIds();
        if (projectIds.isEmpty()) return List.of();
        return outcomes.findByReviewStatusAndProjectIdInOrderByReviewedAtDesc(
                OutcomeReviewStatus.APPROVED, projectIds)
            .stream()
            .map(ResultResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public ResultResponse get(Long id) {
        Outcome outcome = outcomes.findByIdAndReviewStatus(id, OutcomeReviewStatus.APPROVED)
            .orElseThrow(ResultCatalogService::resultNotFound);
        // 项目下架 / 撤回后其成果同步隐藏。
        projects.findByIdAndReviewStatusAndListingStatus(
                outcome.getProjectId(), ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .orElseThrow(ResultCatalogService::resultNotFound);
        return ResultResponse.from(outcome);
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> listForProject(Long projectId) {
        projects.findByIdAndReviewStatusAndListingStatus(
                projectId, ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PROJECT_NOT_FOUND",
                "\u9879\u76ee\u4e0d\u5b58\u5728"));
        return outcomes.findByReviewStatusAndProjectIdInOrderByReviewedAtDesc(
                OutcomeReviewStatus.APPROVED, List.of(projectId))
            .stream()
            .map(ResultResponse::from)
            .toList();
    }

    private List<Long> publishedProjectIds() {
        return projects.findByReviewStatusAndListingStatusOrderByReviewedAtDesc(
                ProjectReviewStatus.APPROVED, ProjectListingStatus.ONLINE)
            .stream()
            .map(Project::getId)
            .toList();
    }

    private static BusinessException resultNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "RESULT_NOT_FOUND", "\u6210\u679c\u4e0d\u5b58\u5728");
    }
}
