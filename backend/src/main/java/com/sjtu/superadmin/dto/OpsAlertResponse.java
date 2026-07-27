package com.sjtu.superadmin.dto;

import com.sjtu.superadmin.domain.OpsAlert;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public record OpsAlertResponse(
    Long id,
    String level,
    String title,
    String source,
    String at,
    String status
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static OpsAlertResponse from(OpsAlert alert) {
        return new OpsAlertResponse(
            alert.getId(),
            alert.getLevel().apiValue(),
            alert.getTitle(),
            alert.getSource(),
            FORMAT.format(alert.getLastFiredAt().atZone(ZONE)),
            alert.getStatus().apiValue()
        );
    }
}
