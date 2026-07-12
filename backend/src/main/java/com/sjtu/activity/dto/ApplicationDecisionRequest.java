package com.sjtu.activity.dto;

import jakarta.validation.constraints.NotBlank;

// 负责人裁决报名申请，status 仅接受 approved / rejected。
public record ApplicationDecisionRequest(
    @NotBlank(message = "\u8bf7\u9009\u62e9\u5ba1\u6279\u7ed3\u679c") String status
) {
}
