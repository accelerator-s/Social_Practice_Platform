package com.sjtu.support.email;

import com.sjtu.support.exception.BusinessException;
import org.springframework.http.HttpStatus;

// 注册、找回密码与成员邀请共用的交大邮箱域名规则。
public final class SjtuEmail {

    public static final String DOMAIN = "sjtu.edu.cn";

    private SjtuEmail() {
    }

    public static void require(String email) {
        int at = email == null ? -1 : email.lastIndexOf('@');
        if (at < 1 || at == email.length() - 1 || !DOMAIN.equals(email.substring(at + 1))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_EMAIL_DOMAIN", "请使用上海交通大学邮箱");
        }
    }
}
