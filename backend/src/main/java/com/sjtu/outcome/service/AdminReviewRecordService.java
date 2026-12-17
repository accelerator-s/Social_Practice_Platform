package com.sjtu.outcome.service;

import com.sjtu.outcome.dto.ReviewRecordResponse;
import com.sjtu.outcome.repository.ReviewHistoryRepository;
import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.support.security.PermissionKeys;
import com.sjtu.support.security.PermissionService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminReviewRecordService {
    private final ReviewHistoryRepository history;
    private final PermissionService permissions;

    public AdminReviewRecordService(ReviewHistoryRepository history, PermissionService permissions) {
        this.history = history;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public List<ReviewRecordResponse> listRecords(AuthenticatedUser currentUser) {
        permissions.requirePermission(currentUser, PermissionKeys.PROJECT_REVIEW);
        return history.findAll();
    }
}
