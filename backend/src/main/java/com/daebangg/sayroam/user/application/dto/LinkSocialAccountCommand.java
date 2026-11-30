package com.daebangg.sayroam.user.application.dto;

import com.daebangg.sayroam.user.domain.SocialProvider;

public record LinkSocialAccountCommand(String verifiedEmail, SocialProvider provider,
                                       String providerUserId, String providerEmail) {
    @Override
    public String toString() {
        return "LinkSocialAccountCommand[redacted]";
    }
}
