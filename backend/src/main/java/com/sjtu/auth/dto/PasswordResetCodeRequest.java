package com.sjtu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetCodeRequest(
    @NotBlank(message = "\u8bf7\u8f93\u5165\u90ae\u7bb1")
    @Email(message = "\u8bf7\u8f93\u5165\u6709\u6548\u90ae\u7bb1")
    @Size(max = 160, message = "\u90ae\u7bb1\u4e0d\u80fd\u8d85\u8fc7 160 \u4e2a\u5b57\u7b26")
    String email
) {
}