package com.daebangg.sayroam.auth.application.dto;

public record EmailVerificationResult(String signupProof, long expiresInSeconds) {
    @Override
    public String toString() {
        return "EmailVerificationResult[signupProof=<redacted>, expiresInSeconds=" + expiresInSeconds + "]";
    }
}
