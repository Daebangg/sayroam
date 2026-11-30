package com.daebangg.sayroam.user.application.dto;

import com.daebangg.sayroam.user.domain.SocialProvider;

import java.time.LocalDateTime;

public record RegisterSocialUserCommand(String email, String nickname, String profileImageUrl,
                                        LocalDateTime verifiedAt, SocialProvider provider,
                                        String providerUserId, String providerEmail) {
    @Override
    public String toString() {
        return "RegisterSocialUserCommand[redacted]";
    }
}
