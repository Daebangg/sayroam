package com.daebangg.sayroam.auth.domain;

import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/** state·브라우저 바인딩·결과 코드·PKCE에 사용하는 256비트 난수. */
public record OAuthSecret(String value) {
    public static final int LENGTH = 43;
    public static final String PATTERN = "^[A-Za-z0-9_-]{43}$";
    private static final SecureRandom RANDOM = new SecureRandom();

    public OAuthSecret {
        if (!isValid(value)) {
            throw new AuthException(AuthErrorCode.SOCIAL_AUTH_INVALID);
        }
    }

    public static OAuthSecret create() {
        byte[] value = new byte[32];
        RANDOM.nextBytes(value);
        return new OAuthSecret(Base64.getUrlEncoder().withoutPadding().encodeToString(value));
    }

    public static boolean isValid(String value) {
        return value != null && value.length() == LENGTH && value.matches(PATTERN);
    }

    public String challenge() {
        try {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required", exception);
        }
    }

    @Override
    public String toString() {
        return "OAuthSecret[redacted]";
    }
}
