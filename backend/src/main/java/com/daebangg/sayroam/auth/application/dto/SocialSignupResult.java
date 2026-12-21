package com.daebangg.sayroam.auth.application.dto;

public record SocialSignupResult(String signupTicket, long expiresInSeconds, boolean emailVerificationRequired, String suggestedEmail) {
    @Override
    public String toString() {
        return "SocialSignupResult[redacted]";
    }
}
