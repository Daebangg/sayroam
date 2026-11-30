package com.daebangg.sayroam.auth.domain;

import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;

import java.security.SecureRandom;
import java.util.Locale;

public record VerificationCode(String value) {
    public static final int LENGTH = 6;
    public static final String PATTERN = "^[0-9]{6}$";
    private static final int CODE_BOUND = 1_000_000;

    public VerificationCode {
        if (value == null || value.length() != LENGTH || !value.matches(PATTERN)) {
            throw new AuthException(AuthErrorCode.EMAIL_CODE_INVALID);
        }
    }

    public static VerificationCode create(SecureRandom random) {
        return new VerificationCode(String.format(Locale.ROOT, "%06d", random.nextInt(CODE_BOUND)));
    }

    @Override
    public String toString() {
        return "VerificationCode[redacted]";
    }
}
