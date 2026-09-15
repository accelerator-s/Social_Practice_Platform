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
    String status,
    String loginAccount,
    boolean unlockAvailable
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static OpsAlertResponse from(OpsAlert alert) {
        return from(alert, null, false);
    }

    public static OpsAlertResponse from(OpsAlert alert, String loginAccount, boolean unlockAvailable) {
        return new OpsAlertResponse(
            alert.getId(),
            alert.getLevel().apiValue(),
            alert.getTitle(),
            alert.getSource(),
            FORMAT.format(alert.getLastFiredAt().atZone(ZONE)),
            alert.getStatus().apiValue(),
            loginAccount,
            unlockAvailable
        );
    }
}
