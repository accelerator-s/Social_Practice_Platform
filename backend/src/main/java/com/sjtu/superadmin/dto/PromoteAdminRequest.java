package com.sjtu.superadmin.dto;

import jakarta.validation.constraints.NotNull;

public record PromoteAdminRequest(
    @NotNull(message = "请选择用户") Long userId
) {
}