package com.sjtu.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MembershipDecisionRequest(
    @NotBlank(message = "请选择处理结果")
    @Pattern(regexp = "(?i)approved|rejected", message = "无效的处理结果")
    String status
) {
}
