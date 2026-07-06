package com.sjtu.account.service;

import com.sjtu.support.security.AuthenticatedUser;
import com.sjtu.user.dto.UserResponse;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    public UserResponse currentUser(AuthenticatedUser currentUser) {
        return UserResponse.from(currentUser.user());
    }
}