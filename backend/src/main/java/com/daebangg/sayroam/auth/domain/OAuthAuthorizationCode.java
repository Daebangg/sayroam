package com.daebangg.sayroam.auth.domain;

import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;

public record OAuthAuthorizationCode(String value) {
    public static final int MAX_LENGTH = 4096;

    public OAuthAuthorizationCode {
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH) {
            throw new AuthException(AuthErrorCode.SOCIAL_AUTH_FAILED);
        }
    }

    @Override
    public String toString() {
        return "OAuthAuthorizationCode[redacted]";
    }
}
