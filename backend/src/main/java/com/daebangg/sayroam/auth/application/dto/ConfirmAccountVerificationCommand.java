package com.daebangg.sayroam.auth.application.dto;

import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;

public record ConfirmAccountVerificationCommand(long userId, long expectedAuthVersion, AccountVerificationPurpose purpose,
                                                 String requestId, String code) {
    @Override
    public String toString() {
        return "ConfirmAccountVerificationCommand[redacted]";
    }
}
