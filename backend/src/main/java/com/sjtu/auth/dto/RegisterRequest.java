package com.sjtu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "请输入姓名")
    @Size(max = 80, message = "姓名不能超过 80 个字符")
    String name,

    @Pattern(regexp = "^\\s*$|\\d{6,32}", message = "请输入有效学号")
    String studentId,

    @NotBlank(message = "请输入邮箱")
    @Email(message = "请输入有效邮箱")
    @Size(max = 160, message = "邮箱不能超过 160 个字符")
    String email,

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 72, message = "密码长度需为 6 到 72 位")
    String password,

    @NotBlank(message = "请确认密码")
    String confirm
) {
}