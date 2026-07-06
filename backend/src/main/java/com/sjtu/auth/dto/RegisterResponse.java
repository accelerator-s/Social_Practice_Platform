package com.sjtu.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RegisterResponse(
    boolean ok,
    String email,
    boolean emailVerified,
    String devVerificationCode
) {
    public static RegisterResponse success(String email, String devVerificationCode) {
        return new RegisterResponse(true, email, false, devVerificationCode);
    }
}