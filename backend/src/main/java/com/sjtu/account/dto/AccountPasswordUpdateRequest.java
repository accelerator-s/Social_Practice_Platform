package com.sjtu.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountPasswordUpdateRequest(
    @NotBlank(message = "请输入当前密码")
    String currentPassword,

    @NotBlank(message = "请输入新密码")
    @Size(max = 72, message = "密码不能超过 72 位")
    String password,

    @NotBlank(message = "请确认新密码")
    String confirm
) {
}