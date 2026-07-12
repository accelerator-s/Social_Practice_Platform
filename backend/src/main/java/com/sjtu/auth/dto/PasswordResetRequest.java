package com.sjtu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetRequest(
    @NotBlank(message = "重置流程已失效")
    @Size(max = 128, message = "重置流程已失效")
    String flowCode,

    @NotBlank(message = "\u8bf7\u8f93\u5165\u90ae\u7bb1")
    @Email(message = "\u8bf7\u8f93\u5165\u6709\u6548\u90ae\u7bb1")
    @Size(max = 160, message = "\u90ae\u7bb1\u4e0d\u80fd\u8d85\u8fc7 160 \u4e2a\u5b57\u7b26")
    String email,

    @NotBlank(message = "\u8bf7\u8f93\u5165\u9a8c\u8bc1\u7801")
    @Pattern(regexp = "[0-9]{6}", message = "\u8bf7\u8f93\u5165 6 \u4f4d\u6570\u5b57\u9a8c\u8bc1\u7801")
    String code,

    @NotBlank(message = "\u8bf7\u8f93\u5165\u65b0\u5bc6\u7801")
    @Size(max = 72, message = "\u5bc6\u7801\u4e0d\u80fd\u8d85\u8fc7 72 \u4f4d")
    String password,

    @NotBlank(message = "\u8bf7\u786e\u8ba4\u65b0\u5bc6\u7801")
    String confirm
) {
}
