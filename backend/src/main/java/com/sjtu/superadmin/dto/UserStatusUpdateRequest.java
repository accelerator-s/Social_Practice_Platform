package com.sjtu.superadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserStatusUpdateRequest(
    @NotBlank(message = "\u8bf7\u9009\u62e9\u8d26\u53f7\u72b6\u6001") String status,
    @Size(max = 200, message = "\u7981\u7528\u539f\u56e0\u4e0d\u80fd\u8d85\u8fc7 200 \u5b57") String reason
) {
}
