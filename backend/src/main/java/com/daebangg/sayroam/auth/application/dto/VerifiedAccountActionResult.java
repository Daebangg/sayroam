package com.daebangg.sayroam.auth.application.dto;

import java.time.Instant;

public record VerifiedAccountActionResult(String email, long authVersion, Instant verifiedAt) {
    @Override
    public String toString() {
        return "VerifiedAccountActionResult[redacted]";
    }
}
