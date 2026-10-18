package com.sjtu.outcome.controller;
import com.sjtu.outcome.dto.OutcomeCategoryResponse;
import com.sjtu.outcome.service.OutcomeCategoryService;
import com.sjtu.outcome.service.OutcomeCategoryService.CategoryRequest;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/workspace/projects/{projectId}/outcome-categories")
public class OutcomeCategoryController {
    private final OutcomeCategoryService categories;
    public OutcomeCategoryController(OutcomeCategoryService categories) { this.categories = categories; }
    @GetMapping
    public List<OutcomeCategoryResponse> list(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long projectId) {
        return categories.list(user, projectId);
    }
    @PostMapping
    public OutcomeCategoryResponse create(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long projectId, @Valid @RequestBody CategoryRequest request) {
        return categories.save(user, projectId, null, request);
    }
    @DeleteMapping("/{id}")
    public java.util.Map<String, Boolean> delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long projectId, @PathVariable Long id) {
        categories.delete(user, projectId, id);
        return java.util.Map.of("deleted", true);
    }
    @PutMapping("/assign/{outcomeId}")
    public com.sjtu.outcome.dto.WorkspaceOutcomeResponse assign(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long projectId, @PathVariable Long outcomeId, @RequestBody Assignment request) {
        return categories.assign(user, projectId, outcomeId, request.categoryId());
    }
    public record Assignment(Long categoryId) {}
    @PutMapping("/{id}")
    public OutcomeCategoryResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long projectId, @PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categories.save(user, projectId, id, request);
    }
}
