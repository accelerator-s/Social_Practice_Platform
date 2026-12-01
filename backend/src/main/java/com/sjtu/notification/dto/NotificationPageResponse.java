package com.sjtu.notification.dto;

import java.util.List;

public record NotificationPageResponse(
    List<NotificationResponse> items,
    String nextCursor,
    boolean hasMore
) {
}
