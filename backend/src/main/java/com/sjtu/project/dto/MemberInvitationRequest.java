package com.sjtu.project.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberInvitationRequest(
    @NotBlank(message = "请输入成员邮箱")
    @Email(message = "请输入有效邮箱")
    @Size(max = 160, message = "邮箱不能超过 160 个字符")
    String email
) {
}
