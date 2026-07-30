package com.sjtu.activity.controller;

import com.sjtu.activity.dto.ActivityResponse;
import com.sjtu.activity.dto.RegistrationRequest;
import com.sjtu.activity.service.ActivityCatalogService;
import com.sjtu.activity.service.RegistrationService;
import com.sjtu.auth.dto.OkResponse;
import com.sjtu.support.security.AuthenticatedUser;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/activities")
public class ActivityCatalogController {

    private final ActivityCatalogService catalog;
    private final RegistrationService registrationService;

    public ActivityCatalogController(ActivityCatalogService catalog, RegistrationService registrationService) {
        this.catalog = catalog;
        this.registrationService = registrationService;
    }

    @GetMapping
    public List<ActivityResponse> list(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return catalog.listAll(currentUser.id());
    }

    @PostMapping("/{id}/register")
    public OkResponse register(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @RequestBody RegistrationRequest request
    ) {
        return registrationService.register(currentUser, id, request);
    }

    @DeleteMapping("/{id}/registration")
    public OkResponse cancelRegistration(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id
    ) {
        return registrationService.cancel(currentUser, id);
    }
}
