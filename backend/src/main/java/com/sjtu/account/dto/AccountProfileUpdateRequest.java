package com.sjtu.account.dto;

// 学号/邮箱是身份字段，不允许本人自助修改；姓名走单字段接口改，均不出现在这里。
public record AccountProfileUpdateRequest(
    String phone,
    String college,
    String grade,
    String bio
) {
}
