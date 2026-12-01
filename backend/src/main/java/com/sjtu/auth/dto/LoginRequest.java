package com.sjtu.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "请输入邮箱") String account,
    @NotBlank(message = "请输入密码") String password
) {
}