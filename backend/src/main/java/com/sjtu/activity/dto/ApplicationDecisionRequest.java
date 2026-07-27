package com.sjtu.activity.dto;

import jakarta.validation.constraints.NotBlank;

// 负责人裁决报名申请，status 仅接受 approved / rejected。
public record ApplicationDecisionRequest(
    @NotBlank(message = "请选择审批结果") String status
) {
}
