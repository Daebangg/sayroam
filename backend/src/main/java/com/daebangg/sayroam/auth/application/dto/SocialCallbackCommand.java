package com.daebangg.sayroam.auth.application.dto;

import com.daebangg.sayroam.user.domain.SocialProvider;

public record SocialCallbackCommand(SocialProvider provider, String state, String code, String error, String browserBinding) {
    @Override
    public String toString() {
        return "SocialCallbackCommand[redacted]";
    }
}
