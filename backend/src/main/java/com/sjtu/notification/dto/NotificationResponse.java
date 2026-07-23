package com.sjtu.notification.dto;

import java.time.Instant;
import java.util.Map;

public record NotificationResponse(
    String id,
    String type,
    String templateKey,
    Map<String, String> params,
    String resourceType,
    String resourceId,
    boolean read,
    Instant date
) {
}
