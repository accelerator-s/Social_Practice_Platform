package com.sjtu.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MemberLimitRequest(
    @NotNull(message = "请填写成员名额")
    @Min(value = 1, message = "成员名额至少为 1")
    @Max(value = 500, message = "成员名额不能超过 500")
    Integer memberLimit
) {
}
