package com.sjtu.outcome.controller;

import com.sjtu.outcome.dto.ReviewRecordResponse;
import com.sjtu.outcome.service.AdminReviewRecordService;
import com.sjtu.support.security.AuthenticatedUser;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reviews")
public class AdminReviewRecordController {

    private final AdminReviewRecordService records;

    public AdminReviewRecordController(AdminReviewRecordService records) {
        this.records = records;
    }

    @GetMapping("/records")
    public List<ReviewRecordResponse> list(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return records.listRecords(currentUser);
    }
}
