package com.daebangg.sayroam.auth.application.dto;

import java.net.URI;

public record SocialAuthorizationResult(URI authorizationUrl, long expiresInSeconds) {
    @Override
    public String toString() {
        return "SocialAuthorizationResult[redacted]";
    }
}
