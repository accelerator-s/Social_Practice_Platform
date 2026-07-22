package com.sjtu.project.dto;

import jakarta.validation.constraints.Size;

public record MembershipApplicationRequest(
    @Size(max = 500, message = "申请理由不能超过 500 个字符")
    String note
) {
}
