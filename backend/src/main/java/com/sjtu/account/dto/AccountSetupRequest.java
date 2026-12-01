package com.sjtu.account.dto;

public record AccountSetupRequest(
    String name,
    String studentId,
    String phone,
    String college,
    String grade,
    String bio
) {
}
