package com.sjtu.superadmin.dto;

import java.util.List;

public record SuperadminUserPageResponse(
    List<SuperadminUserSummaryResponse> items,
    long totalElements,
    int page,
    int size,
    int totalPages
) {
}
