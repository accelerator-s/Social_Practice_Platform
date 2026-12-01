package com.sjtu.superadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserStatusUpdateRequest(
    @NotBlank(message = "请选择账号状态") String status,
    @Size(max = 200, message = "禁用原因不能超过 200 字") String reason
) {
}
