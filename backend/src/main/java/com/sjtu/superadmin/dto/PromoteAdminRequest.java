package com.sjtu.superadmin.dto;

import jakarta.validation.constraints.NotNull;

public record PromoteAdminRequest(
    @NotNull(message = "\u8bf7\u9009\u62e9\u7528\u6237") Long userId
) {
}