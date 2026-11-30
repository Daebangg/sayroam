package com.daebangg.sayroam.auth.application.dto;

public record VerificationRequestResult(String verificationId, long expiresInSeconds, long resendAfterSeconds) {
}
