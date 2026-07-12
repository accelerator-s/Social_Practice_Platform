package com.sjtu.account.dto;

// 姓名/学号/邮箱是身份字段，不允许本人自助修改，故不出现在这里。
public record AccountProfileUpdateRequest(
    String phone,
    String college,
    String grade,
    String bio
) {
}
