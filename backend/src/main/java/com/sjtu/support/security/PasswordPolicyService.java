package com.sjtu.support.security;

import com.sjtu.support.config.PasswordPolicyProperties;
import com.sjtu.support.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PasswordPolicyService {

    private final PasswordPolicyProperties properties;

    public PasswordPolicyService(PasswordPolicyProperties properties) {
        this.properties = properties;
    }

    public void validateForRegistration(String password) {
        if (password == null) {
            throw weakPassword();
        }
        if (password.length() < properties.minLength() || password.length() > properties.maxLength()) {
            throw weakPassword();
        }

        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isLetter(ch)) hasLetter = true;
            if (Character.isDigit(ch)) hasDigit = true;
        }
        if (!hasLetter || !hasDigit) {
            throw weakPassword();
        }
    }

    private BusinessException weakPassword() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_WEAK", "密码至少 8 位，并且包含字母和数字");
    }
}