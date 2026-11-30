package com.daebangg.sayroam.auth.application.dto;

public record VerifiedAccountResult(String email, long authVersion) {
    @Override
    public String toString() {
        return "VerifiedAccountResult[redacted]";
    }
}
