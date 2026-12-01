package com.sjtu.outcome.service;

import com.sjtu.outcome.domain.OutcomeCategory;
import com.sjtu.outcome.dto.OutcomeCategoryResponse;
import com.sjtu.outcome.repository.OutcomeCategoryRepository;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.support.security.*;
import com.sjtu.support.exception.BusinessException;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class OutcomeCategoryService {
    private final OutcomeCategoryRepository categories;
    private final ProjectAccessService access;
    private final com.sjtu.outcome.repository.OutcomeRepository outcomes;
    private final PermissionService permissions;
    public OutcomeCategoryService(OutcomeCategoryRepository categories, ProjectAccessService access, PermissionService permissions, com.sjtu.outcome.repository.OutcomeRepository outcomes) {
        this.categories = categories; this.access = access; this.permissions = permissions; this.outcomes = outcomes;
    }
    @Transactional(readOnly = true)
    public List<OutcomeCategoryResponse> list(AuthenticatedUser user, Long projectId) {
        permissions.requireAuthenticated(user);
        access.requireParticipant(projectId, user.id());
        return categories.findByProjectIdOrderByIdAsc(projectId).stream().map(OutcomeCategoryResponse::from).toList();
    }
    @Transactional
    public OutcomeCategoryResponse save(AuthenticatedUser user, Long projectId, Long id, CategoryRequest request) {
        permissions.requirePermission(user, PermissionKeys.OUTCOME_CREATE_OWN);
        access.requireApproved(access.requireOwner(projectId, user.id()));
        OutcomeCategory category = id == null ? new OutcomeCategory() : require(projectId, id);
        String name = request.name().trim();
        if (categories.existsByProjectIdAndNameAndIdNot(projectId, name, id == null ? -1L : id))
            throw new BusinessException(HttpStatus.CONFLICT, "CATEGORY_NAME_EXISTS", "该分类名称已存在");
        category.setProjectId(projectId);
        category.setName(name);
        category.setDescription(request.description() == null ? "" : request.description().trim());
        return OutcomeCategoryResponse.from(categories.save(category));
    }
    @Transactional
    public void delete(AuthenticatedUser user, Long projectId, Long id) {
        permissions.requirePermission(user, PermissionKeys.OUTCOME_CREATE_OWN);
        access.requireApproved(access.requireOwner(projectId, user.id()));
        OutcomeCategory category = require(projectId, id);
        outcomes.clearCategory(id);
        categories.delete(category);
    }
    @Transactional
    public com.sjtu.outcome.dto.WorkspaceOutcomeResponse assign(AuthenticatedUser user, Long projectId, Long outcomeId, Long categoryId) {
        permissions.requirePermission(user, PermissionKeys.OUTCOME_CREATE_OWN);
        access.requireApproved(access.requireOwner(projectId, user.id()));
        var outcome = outcomes.findByIdForUpdate(outcomeId).filter(o -> o.getProjectId().equals(projectId))
            .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "OUTCOME_NOT_FOUND", "成果不存在"));
        outcome.setCategory(categoryId == null ? null : require(projectId, categoryId));
        return com.sjtu.outcome.dto.WorkspaceOutcomeResponse.from(outcomes.save(outcome), user.id());
    }
    public OutcomeCategory require(Long projectId, Long id) {
        return categories.findByIdAndProjectId(id, projectId).orElseThrow(() ->
            new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OUTCOME_CATEGORY", "请选择本项目的成果分类"));
    }
    public record CategoryRequest(@NotBlank @Size(max = 80) String name, @Size(max = 2000) String description) {}
}
