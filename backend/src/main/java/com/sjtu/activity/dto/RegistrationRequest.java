package com.sjtu.activity.dto;

// 姓名、学号、联系方式只从当前账号读取；旧客户端字段保留兼容但不作为身份来源。
public record RegistrationRequest(
    String name,
    String studentId,
    String contact,
    String note
) {
}
