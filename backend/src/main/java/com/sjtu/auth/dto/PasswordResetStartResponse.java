package com.sjtu.auth.dto;

public record PasswordResetStartResponse(boolean ok, String flowCode) {
    public static PasswordResetStartResponse success(String flowCode) {
        return new PasswordResetStartResponse(true, flowCode);
    }
}
