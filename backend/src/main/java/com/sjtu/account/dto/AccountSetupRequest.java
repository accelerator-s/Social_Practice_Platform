package com.sjtu.account.dto;

public record AccountSetupRequest(
    String studentId,
    String phone,
    String college,
    String grade,
    String bio
) {
}
