package com.sjtu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyEmailRequest(
    @NotBlank(message = "请输入邮箱")
    @Email(message = "请输入有效邮箱")
    String email,

    @NotBlank(message = "请输入验证码")
    @Pattern(regexp = "\\d{6}", message = "请输入 6 位数字验证码")
    String code
) {
}