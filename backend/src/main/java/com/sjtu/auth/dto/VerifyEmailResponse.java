package com.sjtu.auth.dto;

public record VerifyEmailResponse(
    boolean ok,
    boolean emailVerified
) {
    public static VerifyEmailResponse success() {
        return new VerifyEmailResponse(true, true);
    }
}
