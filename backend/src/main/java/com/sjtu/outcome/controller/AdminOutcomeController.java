package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.AdminOutcomeReviewResponse;
import com.sjtu.outcome.service.AdminOutcomeReviewService;
import com.sjtu.project.dto.ReviewDecisionRequest;
import com.sjtu.support.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/outcomes")
public class AdminOutcomeController {

    private final AdminOutcomeReviewService review;

    public AdminOutcomeController(AdminOutcomeReviewService review) {
        this.review = review;
    }

    @GetMapping("/reviews")
    public List<AdminOutcomeReviewResponse> listReviews(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return review.listReviews(currentUser);
    }

    @GetMapping("/reviews/{id}")
    public AdminOutcomeReviewResponse getReview(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id
    ) {
        return review.getReview(currentUser, id);
    }

    @PostMapping("/reviews/{id}/decision")
    public AdminOutcomeReviewResponse decide(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @org.springframework.web.bind.annotation.RequestParam(required = false) Integer expected,
        @Valid @RequestBody ReviewDecisionRequest request,
        HttpServletRequest servletRequest
    ) {
        return review.decide(currentUser, id, expected, request, servletRequest.getRemoteAddr());
    }
}
