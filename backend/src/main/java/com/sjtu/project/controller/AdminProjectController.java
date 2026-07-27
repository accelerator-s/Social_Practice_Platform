package com.sjtu.project.controller;

import com.sjtu.project.dto.AdminProjectReviewResponse;
import com.sjtu.project.dto.AdminReviewStatsResponse;
import com.sjtu.project.dto.ReviewDecisionRequest;
import com.sjtu.project.service.AdminProjectReviewService;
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
@RequestMapping("/api/admin/projects")
public class AdminProjectController {

    private final AdminProjectReviewService review;

    public AdminProjectController(AdminProjectReviewService review) {
        this.review = review;
    }

    @GetMapping("/reviews")
    public List<AdminProjectReviewResponse> reviews(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return review.listReviews(currentUser);
    }

    @GetMapping("/reviews/{id}")
    public AdminProjectReviewResponse reviewDetail(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id
    ) {
        return review.getReview(currentUser, id);
    }

    @PostMapping("/reviews/{id}/decision")
    public AdminProjectReviewResponse decide(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long id,
        @Valid @RequestBody ReviewDecisionRequest request,
        HttpServletRequest servletRequest
    ) {
        return review.decide(currentUser, id, request, servletRequest.getRemoteAddr());
    }

    @GetMapping
    public List<AdminProjectReviewResponse> managed(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return review.listManaged(currentUser);
    }

    @GetMapping("/review-stats")
    public AdminReviewStatsResponse reviewStats(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return review.reviewStats(currentUser);
    }
}
