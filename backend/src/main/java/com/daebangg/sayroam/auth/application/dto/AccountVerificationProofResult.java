package com.daebangg.sayroam.auth.application.dto;

import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;

public record AccountVerificationProofResult(String accountProof, AccountVerificationPurpose purpose, long expiresInSeconds) {
    @Override
    public String toString() {
        return "AccountVerificationProofResult[accountProof=<redacted>, purpose=" + purpose
                + ", expiresInSeconds=" + expiresInSeconds + "]";
    }
}
