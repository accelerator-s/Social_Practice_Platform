package com.sjtu.auth.dto;

public record RegisterResponse(
    boolean ok,
    String email,
    boolean emailVerified
) {
    public static RegisterResponse success(String email) {
        return new RegisterResponse(true, email, false);
    }
}
