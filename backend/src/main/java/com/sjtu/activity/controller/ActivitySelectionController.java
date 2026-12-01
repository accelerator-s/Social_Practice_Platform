package com.sjtu.activity.controller;
import com.sjtu.activity.service.*;
import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.support.security.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.util.List;
@RestController
public class ActivitySelectionController {
    private final ActivityPolicyService policies; private final ActivityCatalogService catalog; private final PermissionService permissions;
    public ActivitySelectionController(ActivityPolicyService policies, ActivityCatalogService catalog, PermissionService permissions) { this.policies=policies; this.catalog=catalog; this.permissions=permissions; }
    public record GroupRequest(String group, List<Long> activityIds, int choices, String countMode, String registrationDeadline) {}
    public record SelectionRequest(String group, List<Long> activityIds) {}
    @PutMapping("/api/workspace/projects/{id}/activity-selection-group")
    public OkResponse configure(@AuthenticationPrincipal AuthenticatedUser user,@PathVariable Long id,@RequestBody GroupRequest request) {
        permissions.requirePermission(user,PermissionKeys.ACTIVITY_MANAGE_OWN);
        policies.configureGroup(id,user.id(),request.group(),request.activityIds(),request.choices(),request.countMode(),request.registrationDeadline());return OkResponse.success();
    }
    @PostMapping("/api/locations/{id}/activity-selection")
    public List<ActivityResponse> select(@AuthenticationPrincipal AuthenticatedUser user,@PathVariable Long id,@RequestBody SelectionRequest request) {
        permissions.requirePermission(user,PermissionKeys.REGISTRATION_CREATE);
        policies.select(id,user.user(),request.group(),request.activityIds());return catalog.listForProject(id,user.id());
    }
}
