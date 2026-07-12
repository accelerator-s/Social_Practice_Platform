package com.sjtu.activity.dto;

// 学生报名表单，字段固定为姓名/学号/联系方式/备注，完整性在 service 校验。
public record RegistrationRequest(
    String name,
    String studentId,
    String contact,
    String note
) {
}
