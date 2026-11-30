package com.daebangg.sayroam.auth.domain;

import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

public record VerificationProof(String value) {
    public static final int LENGTH = 43;
    public static final String PATTERN = "^[A-Za-z0-9_-]{43}$";
    private static final int SECRET_BYTES = 32;

    public VerificationProof {
        if (!isValid(value)) {
            throw new AuthException(AuthErrorCode.SIGNUP_PROOF_INVALID);
        }
    }

    public static VerificationProof create(SecureRandom random) {
        byte[] secret = new byte[SECRET_BYTES];
        random.nextBytes(secret);
        return new VerificationProof(Base64.getUrlEncoder().withoutPadding().encodeToString(secret));
    }

    public static Optional<VerificationProof> parse(String value) {
        return isValid(value) ? Optional.of(new VerificationProof(value)) : Optional.empty();
    }

    private static boolean isValid(String value) {
        return value != null && value.length() == LENGTH && value.matches(PATTERN);
    }

    @Override
    public String toString() {
        return "VerificationProof[redacted]";
    }
}
