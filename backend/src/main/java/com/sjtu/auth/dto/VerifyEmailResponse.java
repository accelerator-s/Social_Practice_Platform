package com.sjtu.auth.dto;

public record VerifyEmailResponse(
    boolean ok,
    boolean emailVerified,
    String setupCode
) {
    public static VerifyEmailResponse success(String setupCode) {
        return new VerifyEmailResponse(true, true, setupCode);
    }
}
