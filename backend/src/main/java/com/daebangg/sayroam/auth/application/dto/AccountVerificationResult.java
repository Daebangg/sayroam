package com.daebangg.sayroam.auth.application.dto;

import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;

public record AccountVerificationResult(String verificationId, AccountVerificationPurpose purpose,
                                long expiresInSeconds, long resendAfterSeconds) {
}
