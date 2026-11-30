package com.daebangg.sayroam.auth.application.dto;

public record PasswordResetVerificationResult(String resetProof, long expiresInSeconds) {
    @Override
    public String toString() {
        return "PasswordResetVerificationResult[resetProof=<redacted>, expiresInSeconds=" + expiresInSeconds + "]";
    }
}
