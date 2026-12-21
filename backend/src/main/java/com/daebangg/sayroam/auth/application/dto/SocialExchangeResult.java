package com.daebangg.sayroam.auth.application.dto;

public record SocialExchangeResult(TokenPairResult tokens, SocialSignupResult signup, boolean newlyRegistered) {
    @Override
    public String toString() {
        return "SocialExchangeResult[redacted]";
    }
}
