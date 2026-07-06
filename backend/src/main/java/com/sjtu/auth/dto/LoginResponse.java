package com.sjtu.auth.dto;

import com.sjtu.user.dto.UserResponse;

public record LoginResponse(boolean ok, UserResponse user) {
}