package com.sjtu.support.security;

import com.sjtu.user.domain.User;

public record AuthenticatedUser(
    Long id,
    String role,
    String status,
    User user
) {
    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(
            user.getId(),
            user.getRole().apiValue(),
            user.getStatus().apiValue(),
            user
        );
    }
}