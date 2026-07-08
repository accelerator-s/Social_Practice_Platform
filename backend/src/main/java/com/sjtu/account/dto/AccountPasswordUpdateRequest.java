package com.sjtu.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountPasswordUpdateRequest(
    @NotBlank(message = "\u8bf7\u8f93\u5165\u5f53\u524d\u5bc6\u7801")
    String currentPassword,

    @NotBlank(message = "\u8bf7\u8f93\u5165\u65b0\u5bc6\u7801")
    @Size(max = 72, message = "\u5bc6\u7801\u4e0d\u80fd\u8d85\u8fc7 72 \u4f4d")
    String password,

    @NotBlank(message = "\u8bf7\u786e\u8ba4\u65b0\u5bc6\u7801")
    String confirm
) {
}