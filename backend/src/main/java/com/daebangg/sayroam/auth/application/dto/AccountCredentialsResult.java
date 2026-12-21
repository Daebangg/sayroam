package com.daebangg.sayroam.auth.application.dto;

public record AccountCredentialsResult(long userId, String passwordHash, long authVersion) {
    @Override
    public String toString() {
        return "AccountCredentialsResult[redacted]";
    }
}
